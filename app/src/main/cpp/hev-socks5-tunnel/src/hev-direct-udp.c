/*
 * OpenDPI Zero-Hop Direct UDP Fast-Path (Full-Cone NAT + DSCP EF Game QoS)
 */

#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <string.h>
#include <unistd.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <arpa/inet.h>
#include <poll.h>
#include <stdatomic.h>

#include <lwip/udp.h>
#include <lwip/pbuf.h>
#include <lwip/ip_addr.h>

#include <hev-task.h>
#include <hev-task-io.h>
#include <hev-task-mutex.h>
#include <hev-memory-allocator.h>

#include "hev-list.h"
#include "hev-compiler.h"
#include "hev-utils.h"
#include "hev-logger.h"
#include "hev-direct-udp.h"

#define DIRECT_UDP_STACK_SIZE     32768
#define DIRECT_UDP_MAX_PACKET     2048
#define DIRECT_UDP_RX_BATCH       64
#define DIRECT_UDP_IDLE_DNS_MS    8000
#define DIRECT_UDP_IDLE_NEW_MS    20000
#define DIRECT_UDP_IDLE_EST_MS    90000
#define DIRECT_UDP_MAX_SESSIONS   512

typedef struct _HevDirectUDPSession HevDirectUDPSession;

struct _HevDirectUDPSession
{
    HevListNode node;
    HevTask *task;
    struct udp_pcb *pcb;
    HevTaskMutex *mutex;
    int fd;
    int is_v6;
    int closed;
    int established;
    int has_dns_orig;
    ip_addr_t dns_orig_ip;
    u16_t dns_orig_port;
    unsigned int last_active_ms;
};

static atomic_int g_direct_udp_enabled = 0;
static atomic_int g_direct_doh_port = 0;
static atomic_int g_direct_hijack_all_dns = 1;

static HevList g_direct_sessions;
static int g_direct_session_count = 0;

void
hev_direct_udp_configure (int enabled, int doh_port, int hijack_all_dns)
{
    atomic_store_explicit (&g_direct_udp_enabled, enabled ? 1 : 0,
                           memory_order_release);
    atomic_store_explicit (&g_direct_doh_port, doh_port > 0 ? doh_port : 0,
                           memory_order_release);
    atomic_store_explicit (&g_direct_hijack_all_dns, hijack_all_dns ? 1 : 0,
                           memory_order_release);
}

int
hev_direct_udp_is_enabled (void)
{
    return atomic_load_explicit (&g_direct_udp_enabled, memory_order_acquire);
}

static int
should_redirect_dns_lwip (const ip_addr_t *dst_ip, u16_t dst_port)
{
    int doh_port = atomic_load_explicit (&g_direct_doh_port, memory_order_acquire);
    if (doh_port <= 0 || dst_port != 53)
        return 0;

    if (atomic_load_explicit (&g_direct_hijack_all_dns, memory_order_acquire))
        return 1;

    if (IP_IS_V4 (dst_ip)) {
        /* 198.18.0.2 in network byte order */
        return ip_2_ip4 (dst_ip)->addr == htonl (0xC6120002u);
    }
    return 0;
}

static void
build_sockaddr_from_lwip (int is_v6, const ip_addr_t *ip, u16_t port,
                          struct sockaddr_storage *out, socklen_t *out_len)
{
    memset (out, 0, sizeof (*out));

    if (is_v6) {
        struct sockaddr_in6 *sa6 = (struct sockaddr_in6 *)out;
        sa6->sin6_family = AF_INET6;
        sa6->sin6_port = htons (port);
        if (IP_IS_V6 (ip)) {
            memcpy (&sa6->sin6_addr, ip_2_ip6 (ip)->addr, 16);
        } else {
            /* IPv4-mapped IPv6 ::ffff:a.b.c.d */
            sa6->sin6_addr.s6_addr[10] = 0xff;
            sa6->sin6_addr.s6_addr[11] = 0xff;
            memcpy (&sa6->sin6_addr.s6_addr[12], &ip_2_ip4 (ip)->addr, 4);
        }
        *out_len = sizeof (*sa6);
    } else {
        struct sockaddr_in *sa4 = (struct sockaddr_in *)out;
        sa4->sin_family = AF_INET;
        sa4->sin_port = htons (port);
        if (IP_IS_V4 (ip)) {
            sa4->sin_addr.s_addr = ip_2_ip4 (ip)->addr;
        }
        *out_len = sizeof (*sa4);
    }
}

static void
build_loopback_sockaddr (int is_v6, int port,
                         struct sockaddr_storage *out, socklen_t *out_len)
{
    memset (out, 0, sizeof (*out));

    if (is_v6) {
        struct sockaddr_in6 *sa6 = (struct sockaddr_in6 *)out;
        sa6->sin6_family = AF_INET6;
        sa6->sin6_port = htons ((uint16_t)port);
        sa6->sin6_addr.s6_addr[10] = 0xff;
        sa6->sin6_addr.s6_addr[11] = 0xff;
        sa6->sin6_addr.s6_addr[12] = 127;
        sa6->sin6_addr.s6_addr[13] = 0;
        sa6->sin6_addr.s6_addr[14] = 0;
        sa6->sin6_addr.s6_addr[15] = 1;
        *out_len = sizeof (*sa6);
    } else {
        struct sockaddr_in *sa4 = (struct sockaddr_in *)out;
        sa4->sin_family = AF_INET;
        sa4->sin_port = htons ((uint16_t)port);
        sa4->sin_addr.s_addr = htonl (INADDR_LOOPBACK);
        *out_len = sizeof (*sa4);
    }
}

static int
sockaddr_to_lwip (const struct sockaddr_storage *sa, ip_addr_t *ip, u16_t *port,
                  int *is_loopback_v4)
{
    *is_loopback_v4 = 0;

    if (sa->ss_family == AF_INET) {
        const struct sockaddr_in *sa4 = (const struct sockaddr_in *)sa;
        ip->type = IPADDR_TYPE_V4;
        ip_2_ip4 (ip)->addr = sa4->sin_addr.s_addr;
        *port = ntohs (sa4->sin_port);
        if (sa4->sin_addr.s_addr == htonl (INADDR_LOOPBACK))
            *is_loopback_v4 = 1;
        return 0;
    }

    if (sa->ss_family == AF_INET6) {
        const struct sockaddr_in6 *sa6 = (const struct sockaddr_in6 *)sa;
        const uint8_t *b = sa6->sin6_addr.s6_addr;
        static const uint8_t v4_prefix[12] = {
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0xff, 0xff
        };
        *port = ntohs (sa6->sin6_port);
        if (memcmp (b, v4_prefix, 12) == 0) {
            uint32_t v4;
            memcpy (&v4, b + 12, 4);
            ip->type = IPADDR_TYPE_V4;
            ip_2_ip4 (ip)->addr = v4;
            if (v4 == htonl (INADDR_LOOPBACK))
                *is_loopback_v4 = 1;
        } else {
            ip->type = IPADDR_TYPE_V6;
            memcpy (ip_2_ip6 (ip)->addr, b, 16);
            ip6_addr_clear_zone (ip_2_ip6 (ip));
        }
        return 0;
    }

    return -1;
}

static void
direct_udp_pcb_recv (void *arg, struct udp_pcb *pcb, struct pbuf *p,
                     const ip_addr_t *addr, u16_t port)
{
    HevDirectUDPSession *self = arg;
    struct sockaddr_storage dst;
    socklen_t dst_len = 0;
    uint8_t flat[DIRECT_UDP_MAX_PACKET];
    const void *payload;
    u16_t len;

    if (!p) {
        self->closed = 1;
        if (self->task)
            hev_task_wakeup (self->task);
        return;
    }

    if (self->closed || self->fd < 0) {
        pbuf_free (p);
        return;
    }

    len = p->tot_len;
    if (len == 0 || len > DIRECT_UDP_MAX_PACKET) {
        pbuf_free (p);
        return;
    }

    if (p->next) {
        pbuf_copy_partial (p, flat, len, 0);
        payload = flat;
    } else {
        payload = p->payload;
    }

    /*
     * In lwIP pretend-UDP mode, pcb->local_ip / pcb->local_port hold the
     * outgoing packet's destination IP & port.
     */
    if (should_redirect_dns_lwip (&pcb->local_ip, pcb->local_port)) {
        int doh_port = atomic_load_explicit (&g_direct_doh_port,
                                             memory_order_acquire);
        self->dns_orig_ip = pcb->local_ip;
        self->dns_orig_port = pcb->local_port;
        self->has_dns_orig = 1;
        build_loopback_sockaddr (self->is_v6, doh_port, &dst, &dst_len);
    } else {
        if (!self->is_v6 && IP_IS_V6 (&pcb->local_ip)) {
            pbuf_free (p);
            return;
        }
        build_sockaddr_from_lwip (self->is_v6, &pcb->local_ip, pcb->local_port,
                                  &dst, &dst_len);
    }

    /* Zero-hop synchronous non-blocking send directly to kernel Wi-Fi/LTE socket */
    (void)sendto (self->fd, payload, len, MSG_DONTWAIT,
                  (const struct sockaddr *)&dst, dst_len);

    self->last_active_ms = hev_time_ms ();
    pbuf_free (p);
}

static void
direct_udp_task_entry (void *data)
{
    HevDirectUDPSession *self = data;
    HevTask *task = hev_task_self ();
    uint8_t rx_buf[DIRECT_UDP_MAX_PACKET];
    int doh_port = atomic_load_explicit (&g_direct_doh_port,
                                         memory_order_acquire);

    if (hev_task_add_fd (task, self->fd, POLLIN) < 0)
        goto cleanup;

    while (!self->closed) {
        int batch = 0;

        while (!self->closed && batch < DIRECT_UDP_RX_BATCH) {
            struct sockaddr_storage src;
            socklen_t src_len = sizeof (src);
            ssize_t n;

            n = recvfrom (self->fd, rx_buf, sizeof (rx_buf), MSG_DONTWAIT,
                          (struct sockaddr *)&src, &src_len);
            if (n < 0) {
                if (errno == EAGAIN || errno == EWOULDBLOCK)
                    break;
                if (errno == EINTR || errno == ECONNREFUSED || errno == EMSGSIZE)
                    continue;
                self->closed = 1;
                break;
            }

            if (n > 0) {
                ip_addr_t src_ip;
                u16_t src_port = 0;
                int is_loopback = 0;

                if (sockaddr_to_lwip (&src, &src_ip, &src_port, &is_loopback) == 0) {
                    if (self->has_dns_orig && is_loopback &&
                        doh_port > 0 && src_port == (u16_t)doh_port) {
                        src_ip = self->dns_orig_ip;
                        src_port = self->dns_orig_port;
                    }

                    struct pbuf *b = pbuf_alloc (PBUF_TRANSPORT, (u16_t)n, PBUF_RAM);
                    if (b) {
                        memcpy (b->payload, rx_buf, (size_t)n);
                        hev_task_mutex_lock (self->mutex);
                        if (self->pcb)
                            udp_sendfrom (self->pcb, b, &src_ip, src_port);
                        hev_task_mutex_unlock (self->mutex);
                        pbuf_free (b);
                    }
                    self->established = 1;
                    self->last_active_ms = hev_time_ms ();
                }
            }
            batch++;
        }

        if (self->closed)
            break;

        if (batch >= DIRECT_UDP_RX_BATCH) {
            hev_task_yield (HEV_TASK_YIELD);
            continue;
        }

        unsigned int now = hev_time_ms ();
        unsigned int timeout_ms = self->has_dns_orig && !self->established
                                      ? DIRECT_UDP_IDLE_DNS_MS
                                      : (self->established ? DIRECT_UDP_IDLE_EST_MS
                                                           : DIRECT_UDP_IDLE_NEW_MS);
        unsigned int elapsed = now - self->last_active_ms;
        if (elapsed >= timeout_ms)
            break;

        unsigned int remain = timeout_ms - elapsed;
        unsigned int left = hev_task_sleep (remain);
        if (left == 0 && (hev_time_ms () - self->last_active_ms) >= timeout_ms)
            break;
    }

cleanup:
    if (self->fd >= 0) {
        hev_task_del_fd (task, self->fd);
        close (self->fd);
        self->fd = -1;
    }

    hev_task_mutex_lock (self->mutex);
    if (self->pcb) {
        udp_recv (self->pcb, NULL, NULL);
        udp_remove (self->pcb);
        self->pcb = NULL;
    }
    hev_task_mutex_unlock (self->mutex);

    hev_list_del (&g_direct_sessions, &self->node);
    if (g_direct_session_count > 0)
        g_direct_session_count--;

    self->task = NULL;
    hev_free (self);
}

static int
open_direct_udp_socket (int *is_v6_out)
{
    int fd = -1;
    int is_v6 = 0;

    fd = socket (AF_INET6, SOCK_DGRAM | SOCK_NONBLOCK | SOCK_CLOEXEC, 0);
    if (fd >= 0) {
        int off = 0;
        if (setsockopt (fd, IPPROTO_IPV6, IPV6_V6ONLY, &off, sizeof (off)) == 0) {
            is_v6 = 1;
        } else {
            close (fd);
            fd = -1;
        }
    }

    if (fd < 0) {
        fd = socket (AF_INET, SOCK_DGRAM | SOCK_NONBLOCK | SOCK_CLOEXEC, 0);
        is_v6 = 0;
    }

    if (fd < 0)
        return -1;

    /* 1 MB socket buffers prevent micro-burst packet loss during RakNet / QUIC bursts */
    int buf_sz = 1048576;
    setsockopt (fd, SOL_SOCKET, SO_RCVBUF, &buf_sz, sizeof (buf_sz));
    setsockopt (fd, SOL_SOCKET, SO_SNDBUF, &buf_sz, sizeof (buf_sz));

    /* DSCP EF (0xB8 = Expedited Forwarding) prioritizes gaming & voice UDP in Wi-Fi WMM */
    int tos = 0xB8;
    setsockopt (fd, IPPROTO_IP, IP_TOS, &tos, sizeof (tos));
    if (is_v6) {
        setsockopt (fd, IPPROTO_IPV6, IPV6_TCLASS, &tos, sizeof (tos));
        struct sockaddr_in6 bind6;
        memset (&bind6, 0, sizeof (bind6));
        bind6.sin6_family = AF_INET6;
        bind6.sin6_addr = in6addr_any;
        bind6.sin6_port = 0;
        (void)bind (fd, (struct sockaddr *)&bind6, sizeof (bind6));
    } else {
        struct sockaddr_in bind4;
        memset (&bind4, 0, sizeof (bind4));
        bind4.sin_family = AF_INET;
        bind4.sin_addr.s_addr = htonl (INADDR_ANY);
        bind4.sin_port = 0;
        (void)bind (fd, (struct sockaddr *)&bind4, sizeof (bind4));
    }

    *is_v6_out = is_v6;
    return fd;
}

int
hev_direct_udp_spawn (struct udp_pcb *pcb, HevTaskMutex *mutex)
{
    HevDirectUDPSession *self;
    HevTask *task;
    int fd, is_v6 = 0;

    /* Evict oldest idle session if cap reached */
    while (g_direct_session_count >= DIRECT_UDP_MAX_SESSIONS) {
        HevListNode *first = hev_list_first (&g_direct_sessions);
        if (!first)
            break;
        HevDirectUDPSession *old = container_of (first, HevDirectUDPSession, node);
        old->closed = 1;
        if (old->task)
            hev_task_wakeup (old->task);
        break;
    }

    fd = open_direct_udp_socket (&is_v6);
    if (fd < 0)
        return -1;

    task = hev_task_new (DIRECT_UDP_STACK_SIZE);
    if (!task) {
        close (fd);
        return -1;
    }

    self = hev_malloc0 (sizeof (HevDirectUDPSession));
    if (!self) {
        hev_task_unref (task);
        close (fd);
        return -1;
    }

    self->task = task;
    self->pcb = pcb;
    self->mutex = mutex;
    self->fd = fd;
    self->is_v6 = is_v6;
    self->last_active_ms = hev_time_ms ();

    hev_list_add_tail (&g_direct_sessions, &self->node);
    g_direct_session_count++;

    udp_recv (pcb, direct_udp_pcb_recv, self);
    hev_task_run (task, direct_udp_task_entry, self);

    return 0;
}

void
hev_direct_udp_terminate_all (void)
{
    HevListNode *node = hev_list_first (&g_direct_sessions);
    while (node) {
        HevDirectUDPSession *s = container_of (node, HevDirectUDPSession, node);
        node = hev_list_node_next (node);
        s->closed = 1;
        if (s->task)
            hev_task_wakeup (s->task);
    }
}
