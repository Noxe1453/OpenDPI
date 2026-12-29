package com.opendpi.app.model

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DpiProfilesTest {

    @Test
    fun tokenizeArgsHandlesSpacesAndQuotes() {
        val tokens = DpiProfiles.tokenizeArgs("""-o 1 -n "www.google.com" -r '1+s' -a 2""")
        assertEquals(listOf("-o", "1", "-n", "www.google.com", "-r", "1+s", "-a", "2"), tokens)
    }

    @Test
    fun buildNativeArgsFiltersConflictingIpAndPort() {
        val args = DpiProfiles.buildNativeArgs(
            listenHost = "127.0.0.1",
            listenPort = 10808,
            profileArgs = "-i 0.0.0.0 -p 9999 -o 1 -r 1+s -a 2",
            maxConnections = 1024,
            bufferSize = 32768
        )
        assertArrayEquals(
            arrayOf("-i", "127.0.0.1", "-p", "10808", "-c", "1024", "-b", "32768", "-z", "1", "-o", "1", "-r", "1+s", "-a", "2"),
            args
        )
    }

    @Test
    fun buildNativeArgsRespectsCustomAwaitInterval() {
        val args = DpiProfiles.buildNativeArgs(
            listenPort = 10808,
            profileArgs = "-z 5 -r 1+s"
        )
        assertEquals(1, args.count { it == "-z" })
        assertTrue(args.contains("5"))
    }

    @Test
    fun buildNativeArgsPrependsExcludedDomainsBypassGroup() {
        val args = DpiProfiles.buildNativeArgs(
            listenPort = 10808,
            profileArgs = "-r 1+s -a 1",
            excludedDomainsFilePath = "/tmp/excluded_domains.txt"
        )
        val hIndex = args.indexOf("-H")
        val rIndex = args.indexOf("-r")
        assertTrue(hIndex > 0)
        assertEquals("/tmp/excluded_domains.txt", args[hIndex + 1])
        assertEquals("-A", args[hIndex + 2])
        assertEquals("n", args[hIndex + 3])
        assertTrue(hIndex < rIndex)
    }

    @Test
    fun allPresetProfilesProduceNonEmptyArgs() {
        assertTrue(DpiProfiles.presets.size >= 5)
        for (preset in DpiProfiles.presets) {
            val tokens = DpiProfiles.tokenizeArgs(preset.args)
            assertFalse("Preset ${preset.id} should not have empty args", tokens.isEmpty())
            val full = DpiProfiles.buildNativeArgs(listenPort = 10808, profileArgs = preset.args)
            assertTrue("Preset ${preset.id} full args missing port", full.contains("10808"))
        }
    }

    @Test
    fun findByIdFallsBackToDefault() {
        assertEquals(DpiProfiles.ID_SMART_AUTO, DpiProfiles.findById("non_existent_id").id)
        assertEquals(DpiProfiles.ID_SUPERONLINE, DpiProfiles.findById(DpiProfiles.ID_SUPERONLINE).id)
    }
}
