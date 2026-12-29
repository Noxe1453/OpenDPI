package com.opendpi.app.vpn

object ByeDpiNative {
    init {
        System.loadLibrary("byedpi")
    }

    external fun nativeSetDnsRedirect(dohPort: Int, hijackAllDns: Boolean)
    external fun nativeStart(args: Array<String>): Int
    external fun nativeStop(): Boolean
    external fun nativeIsRunning(): Boolean
}
