#include <jni.h>
#include <pthread.h>
#include <stdatomic.h>
#include <signal.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/resource.h>
#include <sys/socket.h>
#include <android/log.h>

#include "byedpi/params.h"
#include "byedpi/proxy.h"

#define LOG_TAG "ByeDpiJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern int server_fd;
extern int g_doh_redirect_port;
extern int g_hijack_all_dns;

extern int parse_args(int argc, char **argv);
extern void clear_params(char *line, char **argv);
extern int init(void);
extern int start_event_loop(int srvfd);

static pthread_mutex_t g_mutex = PTHREAD_MUTEX_INITIALIZER;
static pthread_t g_thread;
static int g_thread_joinable = 0;
static atomic_int g_running = 0;
static atomic_int g_listen_fd = -1;

typedef struct {
    int argc;
    char **argv;
} ProxyThreadArgs;

static void reset_params(void) {
    if (params.need_free) {
        free(params.need_free);
        params.need_free = NULL;
    }
    memset(&params, 0, sizeof(params));
    params.await_int = 1;
    params.ipv6 = 1;
    params.resolve = 1;
    params.udp = 1;
    params.max_open = 512;
    params.bfsize = 16384;
    params.baddr.in6.sin6_family = AF_INET6;
    params.laddr.in.sin_family = AF_INET;
    params.debug = 0;

    optind = 1;
    opterr = 0;
}

static void free_thread_args(ProxyThreadArgs *args) {
    if (!args) return;
    if (args->argv) {
        for (int i = 0; i < args->argc; i++) {
            free(args->argv[i]);
        }
        free(args->argv);
    }
    free(args);
}

static void *proxy_thread_main(void *arg) {
    ProxyThreadArgs *targs = (ProxyThreadArgs *)arg;
    signal(SIGPIPE, SIG_IGN);
    // Elevate thread priority to prevent Android big.LITTLE scheduling jitter on gaming UDP
    setpriority(PRIO_PROCESS, 0, -10);

    int fd = atomic_load_explicit(&g_listen_fd, memory_order_acquire);
    if (fd >= 0) {
        LOGI("ByeDPI event loop starting (fd=%d)", fd);
        start_event_loop(fd);
        LOGI("ByeDPI event loop exited");
    }

    atomic_store_explicit(&g_listen_fd, -1, memory_order_release);
    server_fd = -1;

    clear_params(NULL, NULL);
    if (params.need_free) {
        free(params.need_free);
        params.need_free = NULL;
    }
    free_thread_args(targs);
    atomic_store_explicit(&g_running, 0, memory_order_release);
    return NULL;
}

JNIEXPORT void JNICALL
Java_com_opendpi_app_vpn_ByeDpiNative_nativeSetDnsRedirect(
        JNIEnv *env, jobject thiz, jint dohPort, jboolean hijackAllDns) {
    g_doh_redirect_port = (int)dohPort;
    g_hijack_all_dns = hijackAllDns ? 1 : 0;
    LOGI("DNS redirect configured: port=%d hijackAll=%d", g_doh_redirect_port, g_hijack_all_dns);
}

JNIEXPORT jint JNICALL
Java_com_opendpi_app_vpn_ByeDpiNative_nativeStart(
        JNIEnv *env, jobject thiz, jobjectArray argsArray) {
    pthread_mutex_lock(&g_mutex);

    if (atomic_load_explicit(&g_running, memory_order_acquire)) {
        pthread_mutex_unlock(&g_mutex);
        LOGE("ByeDPI already running");
        return -1;
    }
    if (g_thread_joinable) {
        pthread_join(g_thread, NULL);
        g_thread_joinable = 0;
    }

    jsize len = (*env)->GetArrayLength(env, argsArray);
    ProxyThreadArgs *targs = (ProxyThreadArgs *)calloc(1, sizeof(ProxyThreadArgs));
    if (!targs) {
        pthread_mutex_unlock(&g_mutex);
        return -2;
    }
    targs->argc = (int)len + 1;
    targs->argv = (char **)calloc((size_t)(targs->argc + 1), sizeof(char *));
    if (!targs->argv) {
        free(targs);
        pthread_mutex_unlock(&g_mutex);
        return -2;
    }
    targs->argv[0] = strdup("ciadpi");
    for (jsize i = 0; i < len; i++) {
        jstring jstr = (jstring)(*env)->GetObjectArrayElement(env, argsArray, i);
        const char *utf = (*env)->GetStringUTFChars(env, jstr, NULL);
        targs->argv[i + 1] = strdup(utf ? utf : "");
        if (utf) {
            (*env)->ReleaseStringUTFChars(env, jstr, utf);
        }
        (*env)->DeleteLocalRef(env, jstr);
    }

    reset_params();
    int status = parse_args(targs->argc, targs->argv);
    if (status != 0) {
        LOGE("parse_args failed with status=%d", status);
        clear_params(NULL, NULL);
        free_thread_args(targs);
        pthread_mutex_unlock(&g_mutex);
        return -3;
    }

    if (init() < 0) {
        LOGE("byedpi init() failed");
        clear_params(NULL, NULL);
        free_thread_args(targs);
        pthread_mutex_unlock(&g_mutex);
        return -4;
    }

    int fd = listen_socket(&params.laddr);
    if (fd < 0) {
        LOGE("listen_socket() failed");
        clear_params(NULL, NULL);
        free_thread_args(targs);
        pthread_mutex_unlock(&g_mutex);
        return -5;
    }

    atomic_store_explicit(&g_listen_fd, fd, memory_order_release);
    atomic_store_explicit(&g_running, 1, memory_order_release);

    int rc = pthread_create(&g_thread, NULL, proxy_thread_main, targs);
    if (rc != 0) {
        LOGE("pthread_create failed: %d", rc);
        close(fd);
        atomic_store_explicit(&g_listen_fd, -1, memory_order_release);
        atomic_store_explicit(&g_running, 0, memory_order_release);
        clear_params(NULL, NULL);
        free_thread_args(targs);
        pthread_mutex_unlock(&g_mutex);
        return -6;
    }

    g_thread_joinable = 1;
    pthread_mutex_unlock(&g_mutex);
    LOGI("ByeDPI started successfully");
    return 0;
}

JNIEXPORT jboolean JNICALL
Java_com_opendpi_app_vpn_ByeDpiNative_nativeStop(JNIEnv *env, jobject thiz) {
    pthread_mutex_lock(&g_mutex);

    if (!g_thread_joinable) {
        pthread_mutex_unlock(&g_mutex);
        return JNI_TRUE;
    }

    int fd = atomic_load_explicit(&g_listen_fd, memory_order_acquire);
    if (fd >= 0) {
        shutdown(fd, SHUT_RDWR);
    }

    pthread_join(g_thread, NULL);
    g_thread_joinable = 0;
    atomic_store_explicit(&g_running, 0, memory_order_release);
    atomic_store_explicit(&g_listen_fd, -1, memory_order_release);

    pthread_mutex_unlock(&g_mutex);
    LOGI("ByeDPI stopped");
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_opendpi_app_vpn_ByeDpiNative_nativeIsRunning(JNIEnv *env, jobject thiz) {
    return atomic_load_explicit(&g_running, memory_order_acquire) ? JNI_TRUE : JNI_FALSE;
}
