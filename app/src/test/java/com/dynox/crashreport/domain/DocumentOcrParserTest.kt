package com.dynox.crashreport.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentOcrParserTest {

    @Test
    fun parsePolishRegistrationAndPolicy() {
        val raw = """
            Dowód rejestracyjny
            A. WA 8429K
            C.1.1: Jan Kowalski
            D.1: Volkswagen Golf VII
            E WVWZZZAUZKW098765
            PZU SA
            Polisa nr: 908512345678
            Ważna do: 30.06.2027
        """.trimIndent()

        val parsed = DocumentOcrParser.parse(raw)

        assertEquals("WA 8429K", parsed.plateNumber)
        assertEquals("Jan Kowalski", parsed.fullName)
        assertEquals("Volkswagen Golf VII", parsed.vehicleMakeModel)
        assertEquals("WVWZZZAUZKW098765", parsed.vin)
        assertEquals("PZU", parsed.insurerName)
        assertEquals("908512345678", parsed.policyNumber)
        assertEquals("2027-06-30", parsed.policyValidUntil)
        assertEquals(7, parsed.foundCount)
    }

    @Test
    fun parseGermanPlateAndErgoHestiaIsoDate() {
        val raw = """
            Kennzeichen: B AB 1234
            STU Ergo Hestia S.A.
            Policy No: EH-44556677
            Valid until 2027-11-05
            VIN W0LBD6EG5HG012345
        """.trimIndent()

        val parsed = DocumentOcrParser.parse(raw)

        assertEquals("B AB 1234", parsed.plateNumber)
        assertEquals("Ergo Hestia", parsed.insurerName)
        assertEquals("EH-44556677", parsed.policyNumber)
        assertEquals("2027-11-05", parsed.policyValidUntil)
        assertEquals("W0LBD6EG5HG012345", parsed.vin)
    }

    @Test
    fun parseWartaFromNoisyOcrText() {
        val raw = """
            ...noise...
            TUIR WARTA S.A.  ul. Chmielna 85
            NR REJ KR 92A14   NR POLISY: 908211223344
            okres 2026-04-15 - 2027-04-14
        """.trimIndent()

        val parsed = DocumentOcrParser.parse(raw)

        assertEquals("Warta", parsed.insurerName)
        assertEquals("KR 92A14", parsed.plateNumber)
        assertEquals("908211223344", parsed.policyNumber)
        assertEquals("2027-04-14", parsed.policyValidUntil)
    }

    @Test
    fun parseBlankAndGarbageReturnsEmpty() {
        assertEquals(0, DocumentOcrParser.parse("   \n\t ").foundCount)
        val garbage = DocumentOcrParser.parse("hello world no policy here")
        assertNull(garbage.plateNumber)
        assertNull(garbage.vin)
        assertNull(garbage.insurerName)
        assertNull(garbage.policyNumber)
        assertNull(garbage.policyValidUntil)
        assertEquals(0, garbage.foundCount)
    }
}
