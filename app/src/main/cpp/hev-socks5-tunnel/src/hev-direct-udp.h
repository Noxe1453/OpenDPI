/*
 * OpenDPI Zero-Hop Direct UDP Fast-Path (Full-Cone NAT + DSCP EF Game QoS)
 *
 * Bypasses SOCKS5 UDP ASSOCIATE, loopback hops, and ByeDPI epoll for UDP
 * traffic when UDP desync (-a) is not requested. Eliminates TCP handshake
 * latency and enables true multi-peer Full-Cone NAT for Roblox RakNet,
 * Discord Voice, and HTTP/3 QUIC (Instagram / YouTube / TikTok).
 */

#ifndef __HEV_DIRECT_UDP_H__
#define __HEV_DIRECT_UDP_H__

#include <lwip/udp.h>
#include <hev-task-mutex.h>

void hev_direct_udp_configure (int enabled, int doh_port, int hijack_all_dns);
int hev_direct_udp_is_enabled (void);

int hev_direct_udp_spawn (struct udp_pcb *pcb, HevTaskMutex *mutex);
void hev_direct_udp_terminate_all (void);

#endif /* __HEV_DIRECT_UDP_H__ */
