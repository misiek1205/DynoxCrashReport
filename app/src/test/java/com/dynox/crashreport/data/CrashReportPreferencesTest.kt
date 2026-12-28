package com.dynox.crashreport.data

import com.dynox.crashreport.domain.CollisionSketchState
import com.dynox.crashreport.domain.CrashStatementDraft
import com.dynox.crashreport.domain.DamageZone
import com.dynox.crashreport.domain.PartyInfo
import com.dynox.crashreport.domain.RoadPreset
import com.dynox.crashreport.domain.SketchCar
import com.dynox.crashreport.domain.SketchPoint
import com.dynox.crashreport.domain.StatementTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CrashReportPreferencesTest {

    @Test
    fun partyInfoRoundTrip() {
        val party = PartyInfo(
            fullName = "Jan Kowalski",
            address = "ul. Polna 1, Warszawa",
            phone = "+48 500 600 700",
            idOrLicenseNumber = "ABC/123",
            vehicleMakeModel = "Skoda Octavia",
            plateNumber = "WA 12345",
            vin = "TMBJJ7NE0G0123456",
            insurerName = "PZU",
            policyNumber = "908512345678",
            policyValidUntil = "2027-06-30",
        )
        val decoded = CrashReportJsonCodec.decodeParty(CrashReportJsonCodec.encodeParty(party))
        assertEquals(party, decoded)
    }

    @Test
    fun draftRoundTripPreservesFieldsAndZones() {
        val draft = CrashStatementDraft(
            template = StatementTemplate.PL_DE,
            dateIso = "2026-12-28",
            timeHm = "11:45",
            location = "A2 km 412",
            witnessName = "Piotr",
            witnessPhone = "600111222",
            culprit = PartyInfo(fullName = "Max", plateNumber = "B XY 99"),
            victim = PartyInfo(fullName = "Jan", plateNumber = "WA 99999"),
            damagedZones = setOf(DamageZone.FRONT_BUMPER.id, DamageZone.HEADLIGHT.id),
            circumstances = "Zmiana pasa",
            policeCalled = true,
        )
        val decoded = CrashReportJsonCodec.decodeDraft(CrashReportJsonCodec.encodeDraft(draft))
        assertEquals(draft, decoded)
    }

    @Test
    fun sketchRoundTripPreservesCarsRoadAndStrokes() {
        val sketch = CollisionSketchState(
            road = RoadPreset.ROUNDABOUT,
            carA = SketchCar(x = 0.25f, y = 0.6f, angleDeg = 60f),
            carB = SketchCar(x = 0.72f, y = 0.35f, angleDeg = 180f),
            strokes = listOf(
                listOf(SketchPoint(0.2f, 0.2f), SketchPoint(0.4f, 0.3f), SketchPoint(0.6f, 0.4f)),
            ),
        )
        val decoded = CrashReportJsonCodec.decodeSketch(CrashReportJsonCodec.encodeSketch(sketch))
        assertEquals(sketch.road, decoded.road)
        assertEquals(sketch.carA.x, decoded.carA.x, 0.001f)
        assertEquals(sketch.carA.y, decoded.carA.y, 0.001f)
        assertEquals(sketch.carA.angleDeg, decoded.carA.angleDeg, 0.001f)
        assertEquals(sketch.carB.x, decoded.carB.x, 0.001f)
        assertEquals(1, decoded.strokes.size)
        assertEquals(3, decoded.strokes[0].size)
    }

    @Test
    fun corruptJsonFallsBackToDefaults() {
        assertEquals(PartyInfo(), CrashReportJsonCodec.decodeParty("{broken json"))
        assertEquals(CrashStatementDraft().location, CrashReportJsonCodec.decodeDraft("not-json").location)
        val sketch = CrashReportJsonCodec.decodeSketch("{road:[]}")
        assertEquals(RoadPreset.STRAIGHT, sketch.road)
        assertTrue(sketch.strokes.isEmpty())
    }
}
