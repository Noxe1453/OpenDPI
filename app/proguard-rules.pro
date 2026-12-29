-keep class com.opendpi.app.vpn.TunnelNative { *; }
-keep class com.opendpi.app.vpn.ByeDpiNative { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
