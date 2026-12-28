package com.dynox.crashreport.domain

import androidx.compose.runtime.Immutable

@Immutable
data class StatementSection(
    val title: String,
    val lines: List<String>,
)

@Immutable
data class CrashStatementPdfContent(
    val title: String,
    val subtitle: String,
    val headerMeta: String,
    val sections: List<StatementSection>,
    val admissionTitle: String,
    val admissionText: String,
    val sketchTitle: String,
    val signatureA: String,
    val signatureB: String,
    val footerPrefix: String,
    val fileName: String,
)

/**
 * Pure-Kotlin structured PDF document builder (100% JVM unit-testable without native PdfDocument).
 */
object CrashReportPdfContent {

    fun build(draft: CrashStatementDraft): CrashStatementPdfContent {
        val isDe = draft.template == StatementTemplate.PL_DE
        val isEn = draft.template == StatementTemplate.PL_EN

        val title = when (draft.template) {
            StatementTemplate.PL -> "OŚWIADCZENIE SPRAWCY KOLIZJI DROGOWEJ"
            StatementTemplate.PL_DE -> "OŚWIADCZENIE SPRAWCY / UNFALLBERICHT"
            StatementTemplate.PL_EN -> "OŚWIADCZENIE SPRAWCY / ACCIDENT STATEMENT"
        }
        val subtitle = when (draft.template) {
            StatementTemplate.PL -> "Dokument sporządzony na miejscu zdarzenia (Dynox Stłuczka & Oświadczenie PDF)"
            StatementTemplate.PL_DE -> "Dwujęzyczny wzór PL / DE · Zweisprachiges Unfallprotokoll"
            StatementTemplate.PL_EN -> "Bilingual template PL / EN · Road Traffic Accident Statement"
        }

        val dateLabel = when (draft.template) {
            StatementTemplate.PL -> "Data i godzina"
            StatementTemplate.PL_DE -> "Data / Datum"
            StatementTemplate.PL_EN -> "Data / Date"
        }
        val locLabel = when (draft.template) {
            StatementTemplate.PL -> "Miejsce zdarzenia"
            StatementTemplate.PL_DE -> "Miejsce / Ort"
            StatementTemplate.PL_EN -> "Miejsce / Location"
        }
        val headerMeta = "$dateLabel: ${draft.dateIso} ${draft.timeHm}   |   $locLabel: ${draft.location.ifBlank { "........................" }}"

        val sections = buildList {
            add(
                StatementSection(
                    title = when (draft.template) {
                        StatementTemplate.PL -> "1. DANE SPRAWCY KOLIZJI (POJAZD A)"
                        StatementTemplate.PL_DE -> "1. SPRAWCA / UNFALLVERURSACHER (FAHRZEUG A)"
                        StatementTemplate.PL_EN -> "1. SPRAWCA / AT-FAULT DRIVER (VEHICLE A)"
                    },
                    lines = partyLines(draft.culprit, draft.template),
                ),
            )
            add(
                StatementSection(
                    title = when (draft.template) {
                        StatementTemplate.PL -> "2. DANE POSZKODOWANEGO (POJAZD B)"
                        StatementTemplate.PL_DE -> "2. POSZKODOWANY / GESCHÄDIGTER (FAHRZEUG B)"
                        StatementTemplate.PL_EN -> "2. POSZKODOWANY / INJURED PARTY (VEHICLE B)"
                    },
                    lines = partyLines(draft.victim, draft.template),
                ),
            )
            val zoneLabels = DamageZone.entries
                .filter { it.id in draft.damagedZones }
                .map { z ->
                    when (draft.template) {
                        StatementTemplate.PL -> z.labelPl
                        StatementTemplate.PL_DE -> "${z.labelPl} (${z.labelDe})"
                        StatementTemplate.PL_EN -> "${z.labelPl} (${z.labelEn})"
                    }
                }
            val detailsLines = buildList {
                add(
                    "${when (draft.template) {
                        StatementTemplate.PL -> "Uszkodzenia"
                        StatementTemplate.PL_DE -> "Uszkodzenia / Schäden"
                        StatementTemplate.PL_EN -> "Uszkodzenia / Damage"
                    }}: ${if (zoneLabels.isEmpty()) "................................................" else zoneLabels.joinToString(", ")}",
                )
                add(
                    "${when (draft.template) {
                        StatementTemplate.PL -> "Opis okoliczności"
                        StatementTemplate.PL_DE -> "Okoliczności / Unfallhergang"
                        StatementTemplate.PL_EN -> "Okoliczności / Circumstances"
                    }}: ${draft.circumstances.ifBlank { "................................................................" }}",
                )
                if (draft.witnessName.isNotBlank() || draft.witnessPhone.isNotBlank()) {
                    add(
                        "${when (draft.template) {
                            StatementTemplate.PL -> "Świadek"
                            StatementTemplate.PL_DE -> "Świadek / Zeuge"
                            StatementTemplate.PL_EN -> "Świadek / Witness"
                        }}: ${listOf(draft.witnessName, draft.witnessPhone).filter { it.isNotBlank() }.joinToString(", ")}",
                    )
                }
                val policeText = if (draft.policeCalled) {
                    when {
                        isDe -> "TAK / JA"
                        isEn -> "TAK / YES"
                        else -> "TAK"
                    }
                } else {
                    when {
                        isDe -> "NIE / NEIN"
                        isEn -> "NIE / NO"
                        else -> "NIE"
                    }
                }
                add(
                    "${when (draft.template) {
                        StatementTemplate.PL -> "Wezwano Policję"
                        StatementTemplate.PL_DE -> "Policja / Polizei"
                        StatementTemplate.PL_EN -> "Policja / Police"
                    }}: $policeText",
                )
            }
            add(
                StatementSection(
                    title = when (draft.template) {
                        StatementTemplate.PL -> "3. OKOLICZNOŚCI I USZKODZENIA"
                        StatementTemplate.PL_DE -> "3. OKOLICZNOŚCI / UNFALLHERGANG & SCHÄDEN"
                        StatementTemplate.PL_EN -> "3. OKOLICZNOŚCI / CIRCUMSTANCES & DAMAGE"
                    },
                    lines = detailsLines,
                ),
            )
        }

        val admissionTitle = when (draft.template) {
            StatementTemplate.PL -> "4. OŚWIADCZENIE O WINIE"
            StatementTemplate.PL_DE -> "4. OŚWIADCZENIE O WINIE / SCHULDANERKENNTNIS"
            StatementTemplate.PL_EN -> "4. OŚWIADCZENIE O WINIE / ACKNOWLEDGMENT OF FAULT"
        }
        val admissionText = buildString {
            append(
                "Ja, niżej podpisany kierujący pojazdem A, oświadczam, że jestem sprawcą powyższej kolizji drogowej i przyjmuję za nią pełną odpowiedzialność.",
            )
            if (isDe) {
                append(
                    "\nIch, der unten unterzeichnende Fahrer des Fahrzeugs A, erkläre, dass ich den oben genannten Verkehrsunfall verursacht habe und die volle Verantwortung übernehme.",
                )
            } else if (isEn) {
                append(
                    "\nI, the undersigned driver of Vehicle A, hereby acknowledge that I caused the above road traffic collision and accept full responsibility.",
                )
            }
        }

        val sketchTitle = when (draft.template) {
            StatementTemplate.PL -> "5. SZKIC SYTUACYJNY (A = SPRAWCA, B = POSZKODOWANY)"
            StatementTemplate.PL_DE -> "5. SZKIC / SKIZZE (A = VERURSACHER, B = GESCHÄDIGTER)"
            StatementTemplate.PL_EN -> "5. SZKIC / SKETCH (A = AT-FAULT, B = INJURED)"
        }

        val signatureA = when (draft.template) {
            StatementTemplate.PL -> "Czytelny podpis Sprawcy (A)"
            StatementTemplate.PL_DE -> "Podpis Sprawcy / Unterschrift Verursacher (A)"
            StatementTemplate.PL_EN -> "Podpis Sprawcy / Signature of Driver A"
        }
        val signatureB = when (draft.template) {
            StatementTemplate.PL -> "Czytelny podpis Poszkodowanego (B)"
            StatementTemplate.PL_DE -> "Podpis Poszkodowanego / Unterschrift Geschädigter (B)"
            StatementTemplate.PL_EN -> "Podpis Poszkodowanego / Signature of Driver B"
        }

        val footerPrefix = "Dynox Stłuczka & Oświadczenie PDF (${draft.template.labelPl})"
        return CrashStatementPdfContent(
            title = title,
            subtitle = subtitle,
            headerMeta = headerMeta,
            sections = sections,
            admissionTitle = admissionTitle,
            admissionText = admissionText,
            sketchTitle = sketchTitle,
            signatureA = signatureA,
            signatureB = signatureB,
            footerPrefix = footerPrefix,
            fileName = exportFileName(draft),
        )
    }

    fun exportFileName(draft: CrashStatementDraft): String {
        val safeDate = draft.dateIso.replace(Regex("[^0-9-]"), "").ifBlank { "data" }
        val safePlate = draft.culprit.plateNumber
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(16)
            .ifBlank { "kolizja" }
        return "Dynox_Oswiadczenie_${safeDate}_${safePlate}.pdf"
    }

    private fun partyLines(p: PartyInfo, template: StatementTemplate): List<String> {
        val d = "........................"
        val lblName = when (template) {
            StatementTemplate.PL -> "Imię i nazwisko"
            StatementTemplate.PL_DE -> "Imię i nazwisko / Name"
            StatementTemplate.PL_EN -> "Imię i nazwisko / Full name"
        }
        val lblAddr = when (template) {
            StatementTemplate.PL -> "Adres"
            StatementTemplate.PL_DE -> "Adres / Anschrift"
            StatementTemplate.PL_EN -> "Adres / Address"
        }
        val lblPhone = when (template) {
            StatementTemplate.PL -> "Telefon"
            StatementTemplate.PL_DE -> "Telefon / Telefon"
            StatementTemplate.PL_EN -> "Telefon / Phone"
        }
        val lblId = when (template) {
            StatementTemplate.PL -> "Nr prawa jazdy / dowodu"
            StatementTemplate.PL_DE -> "Prawo jazdy / Führerschein"
            StatementTemplate.PL_EN -> "Prawo jazdy / License No."
        }
        val lblVehicle = when (template) {
            StatementTemplate.PL -> "Pojazd (marka/model)"
            StatementTemplate.PL_DE -> "Pojazd / Fahrzeug"
            StatementTemplate.PL_EN -> "Pojazd / Vehicle"
        }
        val lblPlate = when (template) {
            StatementTemplate.PL -> "Nr rejestracyjny"
            StatementTemplate.PL_DE -> "Rejestracja / Kennzeichen"
            StatementTemplate.PL_EN -> "Rejestracja / Plate"
        }
        val lblOc = when (template) {
            StatementTemplate.PL -> "Ubezpieczyciel OC / Polisa"
            StatementTemplate.PL_DE -> "OC / Versicherung & Nr."
            StatementTemplate.PL_EN -> "OC / Insurer & Policy"
        }
        val valid = p.policyValidUntil.takeIf { it.isNotBlank() }?.let { " (ważna do $it)" }.orEmpty()
        return listOf(
            "$lblName: ${p.fullName.ifBlank { d }}   |   $lblPhone: ${p.phone.ifBlank { d }}",
            "$lblAddr: ${p.address.ifBlank { d }}",
            "$lblId: ${p.idOrLicenseNumber.ifBlank { d }}",
            "$lblVehicle: ${p.vehicleMakeModel.ifBlank { d }}   |   $lblPlate: ${p.plateNumber.ifBlank { d }}",
            "VIN: ${p.vin.ifBlank { d }}",
            "$lblOc: ${p.insurerName.ifBlank { d }} / ${p.policyNumber.ifBlank { d }}$valid",
        )
    }
}
