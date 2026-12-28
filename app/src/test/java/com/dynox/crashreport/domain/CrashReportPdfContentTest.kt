package com.dynox.crashreport.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportPdfContentTest {

    private fun baseDraft(template: StatementTemplate): CrashStatementDraft = CrashStatementDraft(
        template = template,
        dateIso = "2026-12-28",
        timeHm = "14:25",
        location = "Warszawa, al. Jerozolimskie 120",
        witnessName = "Anna Zielińska",
        witnessPhone = "+48 601 222 333",
        culprit = PartyInfo(
            fullName = "Tomasz Nowak",
            plateNumber = "WA 48291",
            insurerName = "PZU",
            policyNumber = "908512345678",
            policyValidUntil = "2027-06-30",
        ),
        victim = PartyInfo(
            fullName = "Jan Kowalski",
            plateNumber = "WPI 73K42",
            insurerName = "Warta",
            policyNumber = "908211223344",
        ),
        damagedZones = setOf(DamageZone.REAR_BUMPER.id, DamageZone.TRUNK.id),
        circumstances = "Najechanie na tył przed przejściem.",
        policeCalled = false,
    )

    @Test
    fun buildPolishTemplateIncludesCoreSectionsAndWitness() {
        val doc = CrashReportPdfContent.build(baseDraft(StatementTemplate.PL))

        assertEquals("OŚWIADCZENIE SPRAWCY KOLIZJI DROGOWEJ", doc.title)
        assertEquals(3, doc.sections.size)
        assertTrue(doc.sections[0].lines.any { it.contains("Tomasz Nowak") })
        assertTrue(doc.sections[0].lines.any { it.contains("WA 48291") })
        assertTrue(doc.sections[1].lines.any { it.contains("Jan Kowalski") })
        assertTrue(doc.sections[2].lines.any { it.contains("Zderzak tył") && it.contains("Klapa / tył") })
        assertTrue(doc.sections[2].lines.any { it.contains("Anna Zielińska") })
        assertTrue(doc.sections[2].lines.any { it.contains("NIE") })
        assertFalse(doc.admissionText.contains("Schuld") || doc.admissionText.contains("I, the undersigned"))
        assertEquals("Dynox_Oswiadczenie_2026-12-28_WA_48291.pdf", doc.fileName)
    }

    @Test
    fun buildPolishGermanTemplateContainsBilingualClauseAndPoliceYes() {
        val draft = baseDraft(StatementTemplate.PL_DE).copy(policeCalled = true, witnessName = "", witnessPhone = "")
        val doc = CrashReportPdfContent.build(draft)

        assertTrue(doc.title.contains("UNFALLBERICHT"))
        assertTrue(doc.admissionText.contains("Ich, der unten unterzeichnende Fahrer"))
        assertTrue(doc.sections[2].lines.any { it.contains("TAK / JA") })
        assertTrue(doc.sections[2].lines.any { it.contains("Stoßstange hinten") })
        assertFalse(doc.sections[2].lines.any { it.contains("Zeuge") })
    }

    @Test
    fun buildPolishEnglishTemplateContainsBilingualClause() {
        val doc = CrashReportPdfContent.build(baseDraft(StatementTemplate.PL_EN))

        assertTrue(doc.title.contains("ACCIDENT STATEMENT"))
        assertTrue(doc.admissionText.contains("I, the undersigned driver of Vehicle A"))
        assertTrue(doc.sections[2].lines.any { it.contains("Rear bumper") })
        assertTrue(doc.sections[2].lines.any { it.contains("NIE / NO") })
    }

    @Test
    fun exportFileNameSanitizesMissingOrSpecialPlate() {
        val emptyPlate = CrashStatementDraft(dateIso = "2026/12/28", culprit = PartyInfo(plateNumber = "  "))
        assertEquals("Dynox_Oswiadczenie_20261228_kolizja.pdf", CrashReportPdfContent.exportFileName(emptyPlate))

        val weirdPlate = CrashStatementDraft(dateIso = "2026-12-28", culprit = PartyInfo(plateNumber = "b-ab/1234!"))
        assertEquals("Dynox_Oswiadczenie_2026-12-28_B_AB_1234.pdf", CrashReportPdfContent.exportFileName(weirdPlate))
    }
}
