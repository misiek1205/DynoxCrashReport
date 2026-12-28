package com.dynox.crashreport.domain

import androidx.compose.runtime.Immutable

@Immutable
data class ParsedDocumentFields(
    val fullName: String? = null,
    val vehicleMakeModel: String? = null,
    val plateNumber: String? = null,
    val vin: String? = null,
    val insurerName: String? = null,
    val policyNumber: String? = null,
    val policyValidUntil: String? = null,
    val rawText: String = "",
) {
    val foundCount: Int
        get() = listOf(
            fullName,
            vehicleMakeModel,
            plateNumber,
            vin,
            insurerName,
            policyNumber,
            policyValidUntil,
        ).count { !it.isNullOrBlank() }
}

/**
 * Pure-Kotlin offline parser for OCR text captured from a Polish/EU registration card
 * (Dowód rejestracyjny) or third-party liability (OC) insurance policy.
 */
object DocumentOcrParser {

    private val KNOWN_INSURERS = listOf(
        "ERGO HESTIA",
        "PZU",
        "WARTA",
        "ALLIANZ",
        "GENERALI",
        "UNIQA",
        "LINK4",
        "COMPENSA",
        "WIENER",
        "HDI",
        "AXA",
        "TRASTI",
        "BEESAFE",
        "INTERRISK",
        "TUZ",
        "GOTHAER",
        "PROAMA",
        "MTU",
        "HUK-COBURG",
    )

    private val VIN_REGEX = Regex("""\b([A-HJ-NPR-Z0-9]{17})\b""")
    private val PL_PLATE_REGEX = Regex("""\b([A-Z]{2,3})[\s\-]([A-Z0-9]{4,5})\b""")
    private val DE_PLATE_REGEX = Regex("""\b([A-Z]{1,3})[\s\-]([A-Z]{1,2})[\s\-](\d{1,4}[EH]?)\b""")
    private val POLICY_REGEX = Regex(
        """(?:POLISA(?:\s*(?:NR\.?|NUMER))?|NR\s*POLISY|POLICY(?:\s*NO\.?)?|VERSICHERUNGSSCHEIN(?:-NR\.?)?)\s*[:#]?\s*([A-Z0-9\-/]{6,22})""",
        RegexOption.IGNORE_CASE,
    )
    private val DATE_ISO_REGEX = Regex("""\b(20\d{2})[-./](0[1-9]|1[0-2])[-./](0[1-9]|[12]\d|3[01])\b""")
    private val DATE_DMY_REGEX = Regex("""\b(0[1-9]|[12]\d|3[01])[-./](0[1-9]|1[0-2])[-./](20\d{2})\b""")
    private val EXPIRY_HINT_REGEX = Regex("""(?:DO|WAŻN[AE]|WAZN[AE]|UNTIL|TO|BIS|EXP)""", RegexOption.IGNORE_CASE)

    fun parse(rawText: String): ParsedDocumentFields {
        if (rawText.isBlank()) return ParsedDocumentFields()
        val upper = rawText.uppercase()
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val vin = extractVin(upper)
        val insurer = KNOWN_INSURERS.firstOrNull { upper.contains(it) }?.let { prettyInsurer(it) }
        val policyNumber = extractPolicyNumber(rawText)
        val plate = extractPlate(lines, vin, policyNumber)
        val expiry = extractExpiryDate(lines)
        val vehicleHint = extractLabeledValue(lines, listOf("D.1", "D.3", "MARKA", "POJAZD", "VEHICLE", "MAKE"))
        val nameHint = extractLabeledValue(lines, listOf("C.1.1", "UBEZPIECZONY", "KIEROWCA", "POLICYHOLDER", "OWNER"))

        return ParsedDocumentFields(
            fullName = nameHint,
            vehicleMakeModel = vehicleHint,
            plateNumber = plate,
            vin = vin,
            insurerName = insurer,
            policyNumber = policyNumber,
            policyValidUntil = expiry,
            rawText = rawText,
        )
    }

    private fun extractVin(upper: String): String? {
        val candidate = VIN_REGEX.findAll(upper)
            .map { it.groupValues[1] }
            .firstOrNull { code -> code.any { it.isDigit() } && code.any { it.isLetter() } }
        return candidate
    }

    private fun extractPolicyNumber(rawText: String): String? {
        val match = POLICY_REGEX.find(rawText) ?: return null
        val candidate = match.groupValues[1].trim().uppercase()
        return candidate.takeIf { it.any { ch -> ch.isDigit() } && it.length >= 6 }
    }

    private fun extractPlate(lines: List<String>, vin: String?, policy: String?): String? {
        // Prefer lines with explicit plate marker (A. / nr rej.)
        val prioritized = lines.sortedByDescending { line ->
            val u = line.uppercase()
            when {
                u.contains("NR REJ") || u.contains("REJESTRAC") || u.startsWith("A ") || u.startsWith("A.") -> 2
                u.contains("PLATE") || u.contains("KENNZEICHEN") -> 2
                else -> 0
            }
        }
        val excludedPrefixes = setOf("POL", "NR", "UL", "AL", "PL", "DE", "EN", "OC", "AC", "NIP", "PES", "VIN", "TEL")
        for (line in prioritized) {
            val u = line.uppercase()
            DE_PLATE_REGEX.find(u)?.let { m ->
                val p1 = m.groupValues[1]
                if (p1 !in excludedPrefixes) {
                    return "${m.groupValues[1]} ${m.groupValues[2]} ${m.groupValues[3]}"
                }
            }
            for (m in PL_PLATE_REGEX.findAll(u)) {
                val prefix = m.groupValues[1]
                val suffix = m.groupValues[2]
                val joined = "$prefix$suffix"
                if (prefix in excludedPrefixes) continue
                if (!suffix.any { it.isDigit() }) continue
                if (vin != null && vin.contains(joined)) continue
                if (policy != null && policy.replace("-", "").contains(joined)) continue
                return "$prefix $suffix"
            }
        }
        return null
    }

    private fun extractExpiryDate(lines: List<String>): String? {
        val dates = mutableListOf<Pair<String, Boolean>>()
        for (line in lines) {
            val hasHint = EXPIRY_HINT_REGEX.containsMatchIn(line)
            DATE_ISO_REGEX.findAll(line).forEach { m ->
                dates.add("${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]}" to hasHint)
            }
            DATE_DMY_REGEX.findAll(line).forEach { m ->
                dates.add("${m.groupValues[3]}-${m.groupValues[2]}-${m.groupValues[1]}" to hasHint)
            }
        }
        if (dates.isEmpty()) return null
        // Prefer dates on a line with expiry hint; otherwise take the latest date found
        val hinted = dates.filter { it.second }.map { it.first }
        return (hinted.ifEmpty { dates.map { it.first } }).maxOrNull()
    }

    private fun extractLabeledValue(lines: List<String>, labels: List<String>): String? {
        for (line in lines) {
            val upper = line.uppercase()
            for (label in labels) {
                if (upper.startsWith("$label:") || upper.startsWith("$label ")) {
                    val value = line.substring(label.length).trim().trimStart(':', '-', '.')
                        .trim()
                    if (value.length in 3..48) return value
                }
            }
        }
        return null
    }

    private fun prettyInsurer(raw: String): String = when (raw) {
        "ERGO HESTIA" -> "Ergo Hestia"
        "PZU" -> "PZU"
        "UNIQA" -> "UNIQA"
        "HDI" -> "HDI"
        "AXA" -> "AXA"
        "TUZ" -> "TUZ"
        "MTU" -> "MTU"
        "LINK4" -> "Link4"
        "HUK-COBURG" -> "HUK-COBURG"
        else -> raw.lowercase().replaceFirstChar { it.uppercase() }
    }
}
