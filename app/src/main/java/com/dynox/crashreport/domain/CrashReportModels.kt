package com.dynox.crashreport.domain

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class StatementTemplate(val code: String, val labelPl: String, val labelEn: String) {
    PL("PL", "PL", "PL"),
    PL_DE("PL_DE", "PL / DE", "PL / DE"),
    PL_EN("PL_EN", "PL / EN", "PL / EN"),
}

enum class RoadPreset(val labelPl: String, val labelEn: String, val labelDe: String) {
    STRAIGHT("Prosta", "Straight", "Gerade"),
    CROSSROADS("Skrzyżowanie", "Crossroads", "Kreuzung"),
    ROUNDABOUT("Rondo", "Roundabout", "Kreisverkehr"),
    PARKING("Parking", "Parking", "Parkplatz"),
}

enum class DamageZone(
    val id: String,
    val labelPl: String,
    val labelEn: String,
    val labelDe: String,
) {
    FRONT_BUMPER("front_bumper", "Zderzak przód", "Front bumper", "Stoßstange vorne"),
    REAR_BUMPER("rear_bumper", "Zderzak tył", "Rear bumper", "Stoßstange hinten"),
    LEFT_SIDE("left_side", "Bok lewy", "Left side", "Linke Seite"),
    RIGHT_SIDE("right_side", "Bok prawy", "Right side", "Rechte Seite"),
    HOOD("hood", "Maska", "Hood", "Motorhaube"),
    TRUNK("trunk", "Klapa / tył", "Trunk", "Kofferraum"),
    HEADLIGHT("headlight", "Reflektor / lampa", "Headlight / lamp", "Scheinwerfer"),
    WINDSHIELD("windshield", "Szyba", "Windshield", "Windschutzscheibe"),
    FENDER("fender", "Błotnik", "Fender", "Kotflügel"),
    WHEEL("wheel", "Koło / felga", "Wheel / rim", "Rad / Felge"),
}

@Immutable
data class PartyInfo(
    val fullName: String = "",
    val address: String = "",
    val phone: String = "",
    val idOrLicenseNumber: String = "",
    val vehicleMakeModel: String = "",
    val plateNumber: String = "",
    val vin: String = "",
    val insurerName: String = "",
    val policyNumber: String = "",
    val policyValidUntil: String = "",
) {
    fun isFilled(): Boolean = listOf(
        fullName,
        address,
        phone,
        idOrLicenseNumber,
        vehicleMakeModel,
        plateNumber,
        vin,
        insurerName,
        policyNumber,
    ).any { it.isNotBlank() }

    fun applyOcr(parsed: ParsedDocumentFields): PartyInfo = copy(
        fullName = parsed.fullName?.takeIf { fullName.isBlank() } ?: fullName,
        vehicleMakeModel = parsed.vehicleMakeModel?.takeIf { vehicleMakeModel.isBlank() } ?: vehicleMakeModel,
        plateNumber = parsed.plateNumber ?: plateNumber,
        vin = parsed.vin ?: vin,
        insurerName = parsed.insurerName ?: insurerName,
        policyNumber = parsed.policyNumber ?: policyNumber,
        policyValidUntil = parsed.policyValidUntil ?: policyValidUntil,
    )
}

@Immutable
data class SketchCar(
    val x: Float,
    val y: Float,
    val angleDeg: Float = 0f,
)

@Immutable
data class SketchPoint(
    val x: Float,
    val y: Float,
)

@Immutable
data class CollisionSketchState(
    val road: RoadPreset = RoadPreset.STRAIGHT,
    val carA: SketchCar = SketchCar(x = 0.34f, y = 0.54f, angleDeg = 0f),
    val carB: SketchCar = SketchCar(x = 0.64f, y = 0.48f, angleDeg = 0f),
    val strokes: List<List<SketchPoint>> = emptyList(),
)

@Immutable
data class CrashStatementDraft(
    val template: StatementTemplate = StatementTemplate.PL,
    val dateIso: String = LocalDate.now().toString(),
    val timeHm: String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
    val location: String = "",
    val witnessName: String = "",
    val witnessPhone: String = "",
    val culprit: PartyInfo = PartyInfo(),
    val victim: PartyInfo = PartyInfo(),
    val damagedZones: Set<String> = emptySet(),
    val circumstances: String = "",
    val policeCalled: Boolean = false,
)

@Immutable
data class SosChecklistItem(
    val id: String,
    val titlePl: String,
    val titleEn: String,
    val detailPl: String,
    val detailEn: String,
)

object SosChecklistCatalog {
    val ITEMS: List<SosChecklistItem> = listOf(
        SosChecklistItem(
            id = "secure_scene",
            titlePl = "Zabezpiecz miejsce i włącz awaryjne",
            titleEn = "Secure the scene & hazard lights",
            detailPl = "Załóż kamizelkę odblaskową i ustaw trójkąt (teren zabudowany: tuż za autem, poza miastem: 30–50 m, autostrada: 100 m).",
            detailEn = "Put on a high-vis vest and place the warning triangle (city: behind car, rural: 30–50 m, highway: 100 m).",
        ),
        SosChecklistItem(
            id = "check_injuries",
            titlePl = "Sprawdź, czy nikt nie ucierpiał",
            titleEn = "Check if anyone is injured",
            detailPl = "Jeśli ktokolwiek jest ranny lub doszło do sporu — natychmiast zadzwoń pod 112 i nie podpisuj oświadczenia.",
            detailEn = "If anyone is injured or fault is disputed, call 112 immediately and wait for police.",
        ),
        SosChecklistItem(
            id = "take_photos",
            titlePl = "Zrób zdjęcia przed przestawieniem aut",
            titleEn = "Take photos before moving vehicles",
            detailPl = "Sfotografuj ogólny widok skrzyżowania, tablice, uszkodzenia obu aut, ślady hamowania oraz dowody i polisy OC.",
            detailEn = "Shoot wide scene view, license plates, damage on both cars, skid marks, registrations, and insurance cards.",
        ),
        SosChecklistItem(
            id = "check_oc",
            titlePl = "Sprawdź ważność polisy OC sprawcy",
            titleEn = "Verify the other driver's insurance",
            detailPl = "Możesz jednym kliknięciem sprawdzić aktywne OC w bazie UFG (wymaga internetu w przeglądarce).",
            detailEn = "Use the 1-tap UFG link below to confirm active Polish third-party liability (OC) coverage.",
        ),
        SosChecklistItem(
            id = "sign_statement",
            titlePl = "Spisz i podpiszcie oświadczenie PDF",
            titleEn = "Fill & sign the PDF statement",
            detailPl = "Wypełnij zakładkę „Oświadczenie”, naszkicuj sytuację, wygeneruj PDF A4 i niech obie strony go podpiszą (druk lub dwa egzemplarze).",
            detailEn = "Complete the Statement tab, sketch the scene, generate the A4 PDF, and have both drivers sign.",
        ),
        SosChecklistItem(
            id = "report_insurer",
            titlePl = "Zgłoś szkodę ubezpieczycielowi",
            titleEn = "Notify the insurer",
            detailPl = "Prześlij podpisany PDF oraz zdjęcia ze zdarzenia bezpośrednio ubezpieczycielowi sprawcy (lub przez BLS u swojego).",
            detailEn = "Send the signed PDF statement and photos to the at-fault driver's insurer promptly.",
        ),
    )
}

object SampleStatementFactory {
    fun createSample(isPolish: Boolean): CrashStatementDraft = if (isPolish) {
        CrashStatementDraft(
            template = StatementTemplate.PL,
            dateIso = LocalDate.now().toString(),
            timeHm = "14:25",
            location = "Warszawa, al. Jerozolimskie 120 (pas środkowy)",
            witnessName = "Anna Zielińska",
            witnessPhone = "+48 601 222 333",
            culprit = PartyInfo(
                fullName = "Tomasz Nowak",
                address = "ul. Polna 14/8, 00-625 Warszawa",
                phone = "+48 600 111 222",
                idOrLicenseNumber = "ABC12345/24/1412",
                vehicleMakeModel = "Opel Astra K 1.4T",
                plateNumber = "WA 48291",
                vin = "W0LBD6EG5HG012345",
                insurerName = "PZU",
                policyNumber = "908512345678",
                policyValidUntil = "2027-06-30",
            ),
            victim = PartyInfo(
                fullName = "Jan Kowalski",
                address = "ul. Słoneczna 7, 05-500 Piaseczno",
                phone = "+48 502 333 444",
                idOrLicenseNumber = "DEF67890/21/1418",
                vehicleMakeModel = "Volkswagen Golf VII 1.5 TSI",
                plateNumber = "WPI 73K42",
                vin = "WVWZZZAUZKW098765",
                insurerName = "Warta",
                policyNumber = "908211223344",
                policyValidUntil = "2027-04-15",
            ),
            damagedZones = setOf(DamageZone.REAR_BUMPER.id, DamageZone.TRUNK.id),
            circumstances = "Pojazd A (Opel Astra) nie zachował bezpiecznego odstępu i najechał na tył pojazdu B (VW Golf), który zatrzymał się przed przejściem dla pieszych.",
            policeCalled = false,
        )
    } else {
        CrashStatementDraft(
            template = StatementTemplate.PL_EN,
            dateIso = LocalDate.now().toString(),
            timeHm = "14:25",
            location = "Warsaw, al. Jerozolimskie 120 (middle lane)",
            witnessName = "Anna Zielinska",
            witnessPhone = "+48 601 222 333",
            culprit = PartyInfo(
                fullName = "Thomas Miller",
                address = "Hauptstr. 14, 10115 Berlin",
                phone = "+49 170 555 1234",
                idOrLicenseNumber = "B123456789",
                vehicleMakeModel = "Opel Astra K 1.4T",
                plateNumber = "B AB 4821",
                vin = "W0LBD6EG5HG012345",
                insurerName = "Allianz",
                policyNumber = "ALZ-88442211",
                policyValidUntil = "2027-06-30",
            ),
            victim = PartyInfo(
                fullName = "Jan Kowalski",
                address = "ul. Sloneczna 7, 05-500 Piaseczno",
                phone = "+48 502 333 444",
                idOrLicenseNumber = "DEF67890/21/1418",
                vehicleMakeModel = "Volkswagen Golf VII 1.5 TSI",
                plateNumber = "WPI 73K42",
                vin = "WVWZZZAUZKW098765",
                insurerName = "Warta",
                policyNumber = "908211223344",
                policyValidUntil = "2027-04-15",
            ),
            damagedZones = setOf(DamageZone.REAR_BUMPER.id, DamageZone.TRUNK.id),
            circumstances = "Vehicle A failed to keep a safe distance and rear-ended Vehicle B stopped before a pedestrian crossing.",
            policeCalled = false,
        )
    }
}
