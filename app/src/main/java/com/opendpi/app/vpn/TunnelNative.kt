package com.opendpi.app.vpn

/**
 * JNI wrapper registered dynamically by libhev-socks5-tunnel.so (hev-jni.c).
 * Class and method names must match PKGNAME / CLSNAME in Android.mk.
 */
object TunnelNative {
    init {
        System.loadLibrary("hev-socks5-tunnel")
    }

    @JvmStatic
    external fun TProxyStartService(configPath: String, fd: Int): Boolean

    @JvmStatic
    external fun TProxyStopService(): Boolean

    @JvmStatic
    external fun TProxyIsRunning(): Boolean

    @JvmStatic
    external fun TProxyGetStats(): LongArray

    @JvmStatic
    external fun TProxyConfigureDirectUdp(enabled: Boolean, dohPort: Int, hijackAllDns: Boolean)
}
