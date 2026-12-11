package cz.motonavigace

import cz.motonavigace.CaponordEcu.Pid
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class CaponordEcuTest {

    /** Simulovaný adaptér s jednotkou: odpovídá jako ELM327 s ATH1 a ATS0. */
    private class FakeEcu(var seed: Int = 0x8482, var keyAccepted: Boolean = true) : ElmLink {
        val sent = mutableListOf<String>()
        var unlocked = false
        val values = mutableMapOf(0x003B to 0x1518, 0x0004 to 0x0039, 0x0003 to 0x0078, 0x0028 to 0x005D)

        override fun command(cmd: String): List<String> {
            sent += cmd
            if (cmd == "ATWS") return listOf("ELM327 v1.5")
            if (cmd.startsWith("AT")) return listOf("OK")
            return when {
                cmd == "270302" -> listOf("BUS INIT: ...OK", frame(0x67, 0x03, 0x02, seed shr 8, seed and 0xFF))
                cmd.startsWith("270302") -> {
                    val key = cmd.substring(6).toInt(16)
                    if (keyAccepted && key == CaponordEcu.key(seed)) { unlocked = true; listOf(frame(0x67, 0x03, 0x02)) }
                    else listOf(frame(0x7F, 0x35))
                }
                // Uložené chyby ve dvou řádcích: P0230, P1231 a prázdná místa
                cmd == "03" -> listOf(frame(0x43, 0x02, 0x30, 0x12, 0x31, 0x00, 0x00), frame(0x43, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00))
                cmd == "1800FF00" -> listOf(frame(0x58, 0x01, 0x02, 0x30, 0x24))
                cmd == "07" -> listOf("NO DATA").also { throw ElmException("07: NO DATA") }
                cmd.length <= 8 && !cmd.startsWith("22") -> listOf(frame(0x7F, cmd.substring(0, 2).toInt(16), 0x11))
                cmd.startsWith("22") && !unlocked -> listOf(frame(0x7F, 0x33))
                cmd.startsWith("22") -> {
                    val id = cmd.substring(2).toInt(16)
                    val v = values[id] ?: return listOf("NO DATA")
                    listOf(frame(0x62, id shr 8, id and 0xFF, v shr 8, v and 0xFF))
                }
                else -> listOf("?")
            }
        }

        private fun frame(vararg payload: Int): String {
            val bytes = listOf(0x48, 0x6B, 0xD1) + payload.toList()
            return (bytes + (bytes.sum() and 0xFF)).joinToString("") { "%02X".format(it) }
        }
    }

    @Test
    fun keyMatchesBothPublishedPairs() {
        assertEquals(0x3792, CaponordEcu.key(0x8482))
        assertEquals(0xCBD3, CaponordEcu.key(0x657B))
    }

    @Test
    fun parsesPublishedFrames() {
        assertArrayEquals(bytes(0x62, 0x00, 0x04, 0x00, 0x39), CaponordEcu.parseFrame("486BD1620004003923"))
        assertArrayEquals(bytes(0x62, 0x00, 0x28, 0x00, 0x5D), CaponordEcu.parseFrame("486BD1620028005D6B"))
        assertArrayEquals(bytes(0x7F, 0x33), CaponordEcu.parseFrame("486BD17F3336"))
        assertArrayEquals(bytes(0x41, 0x00, 0xBE, 0x16, 0x90, 0x11), CaponordEcu.parseFrame("486BD14100BE1690113A"))
    }

    @Test
    fun rejectsBadChecksumAndNonFrames() {
        assertNull(CaponordEcu.parseFrame("486BD1620004003924"))
        assertNull(CaponordEcu.parseFrame("BUS INIT: ...OK"))
        assertNull(CaponordEcu.parseFrame("OK"))
    }

    @Test
    fun connectsUnlocksAndDecodes() {
        val ecu = FakeEcu()
        val caponord = CaponordEcu(ecu)
        caponord.connect()
        assertTrue(ecu.unlocked)
        assertEquals("270302" + "3792", ecu.sent.last())
        assertEquals(1350.0, caponord.read(Pid.RPM), 0.0)
        assertEquals(17.0, caponord.read(Pid.AIR), 0.0)
        assertEquals(80.0, caponord.read(Pid.COOLANT), 0.0)
        assertEquals(0.465, caponord.read(Pid.O2), 1e-9)
    }

    @Test
    fun zeroSeedMeansAlreadyUnlocked() {
        val ecu = FakeEcu(seed = 0).apply { unlocked = true }
        CaponordEcu(ecu).connect()
        assertTrue(ecu.sent.none { it.startsWith("270302") && it.length > 6 })
    }

    @Test(expected = EcuLockedException::class)
    fun rejectedKeyIsNotRetried() {
        val ecu = FakeEcu(keyAccepted = false)
        try {
            CaponordEcu(ecu).connect()
        } finally {
            assertEquals(1, ecu.sent.count { it.startsWith("270302") && it.length > 6 })
        }
    }

    @Test(expected = EcuSecurityDeniedException::class)
    fun readWithoutUnlockIsReported() {
        CaponordEcu(FakeEcu()).read(Pid.RPM)
    }

    @Test
    fun onlyReadingServicesAreSent() {
        val ecu = FakeEcu()
        val caponord = CaponordEcu(ecu)
        // Mazání chyb (04, 14), zápis (2E, 3B, 3D), řízení akčních členů (30, 31)
        for (service in listOf(0x04, 0x14, 0x2E, 0x30, 0x31, 0x3B, 0x3D)) {
            try {
                caponord.request(bytes(service, 0x00))
                fail("Služba 0x%02X neměla projít".format(service))
            } catch (_: IllegalArgumentException) {
            }
        }
        // Služba 27 jen s rámcem odemčení
        try {
            caponord.request(bytes(0x27, 0x01))
            fail("Jiné 0x27 než odemčení nemělo projít")
        } catch (_: IllegalArgumentException) {
        }
        assertTrue(ecu.sent.isEmpty())
    }

    @Test
    fun dtcCodesAreFormatted() {
        assertEquals("P0230", CaponordEcu.dtc(0x0230))
        assertEquals("P1231", CaponordEcu.dtc(0x1231))
        assertEquals("C0123", CaponordEcu.dtc(0x4123))
        assertEquals("U0100", CaponordEcu.dtc(0xC100))
    }

    @Test
    fun dtcProbesShowRawRepliesAndCodes() {
        val caponord = CaponordEcu(FakeEcu())
        val stored = caponord.probe(CaponordEcu.DtcProbe.OBD_STORED)
        assertEquals("03", stored.request)
        assertEquals(listOf("P0230", "P1231"), stored.codes)
        assertTrue(stored.reply.startsWith("43023012310000"))

        val byStatus = caponord.probe(CaponordEcu.DtcProbe.KWP_BY_STATUS_ALL)
        assertEquals(listOf("P0230"), byStatus.codes)

        // Nepodporovaný dotaz: odpověď je vidět, kódy žádné, nic nespadne
        val unsupported = caponord.probe(CaponordEcu.DtcProbe.KWP_READ_DTC)
        assertEquals("7F1311", unsupported.reply)
        assertTrue(unsupported.codes.isEmpty())

        val noData = caponord.probe(CaponordEcu.DtcProbe.OBD_PENDING)
        assertTrue(noData.reply.contains("NO DATA"))
    }

    @Test
    fun clearingCodesIsStillRefused() {
        val ecu = FakeEcu()
        for (msg in listOf(bytes(0x04), bytes(0x14, 0xFF, 0x00))) {
            try {
                CaponordEcu(ecu).request(msg)
                fail("Mazání chyb nemělo projít")
            } catch (_: IllegalArgumentException) {
            }
        }
        assertTrue(ecu.sent.isEmpty())
    }

    @Test
    fun elmReadsUntilPromptAndSkipsEcho() {
        val out = ByteArrayOutputStream()
        val elm = Elm327(ByteArrayInputStream("220004\rBUS INIT: ...OK\r486BD1620004003923\r\r>".toByteArray()), out)
        assertEquals(listOf("BUS INIT: ...OK", "486BD1620004003923"), elm.command("220004"))
        assertEquals("220004\r", out.toString())
    }

    @Test(expected = ElmException::class)
    fun elmReportsNoData() {
        Elm327(ByteArrayInputStream("NO DATA\r\r>".toByteArray()), ByteArrayOutputStream()).command("22003B")
    }

    @Test(expected = ElmException::class)
    fun elmTimesOutWithoutPrompt() {
        Elm327(ByteArrayInputStream("486BD1".toByteArray()), ByteArrayOutputStream(), timeoutMs = 50).command("22003B")
    }

    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }
}
