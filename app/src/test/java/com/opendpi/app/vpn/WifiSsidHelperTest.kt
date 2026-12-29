package com.opendpi.app.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiSsidHelperTest {

    @Test
    fun normalizesQuotedAndUnknownSsids() {
        assertEquals("Ev_Fiber_5G", WifiSsidHelper.normalizeSsid("\"Ev_Fiber_5G\""))
        assertEquals("CafeWifi", WifiSsidHelper.normalizeSsid("  CafeWifi  "))
        assertNull(WifiSsidHelper.normalizeSsid("<unknown ssid>"))
        assertNull(WifiSsidHelper.normalizeSsid("\"<unknown ssid>\""))
        assertNull(WifiSsidHelper.normalizeSsid("   "))
        assertNull(WifiSsidHelper.normalizeSsid(null))
    }

    @Test
    fun matchesTrustedSsidsCaseInsensitively() {
        val trusted = setOf("Ev_Fiber_5G", "OfisWiFi")
        assertTrue(WifiSsidHelper.isTrusted("\"ev_fiber_5g\"", trusted))
        assertTrue(WifiSsidHelper.isTrusted("OFISWIFI", trusted))
        assertFalse(WifiSsidHelper.isTrusted("Kafe_Misafir", trusted))
        assertFalse(WifiSsidHelper.isTrusted("<unknown ssid>", trusted))
    }
}
