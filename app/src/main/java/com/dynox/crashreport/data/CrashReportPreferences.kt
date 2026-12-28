package com.dynox.crashreport.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dynox.crashreport.domain.CollisionSketchState
import com.dynox.crashreport.domain.CrashStatementDraft
import com.dynox.crashreport.domain.PartyInfo
import com.dynox.crashreport.domain.RoadPreset
import com.dynox.crashreport.domain.SketchCar
import com.dynox.crashreport.domain.SketchPoint
import com.dynox.crashreport.domain.StatementTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

enum class AppThemeMode { SYSTEM, DARK, LIGHT }
enum class AppTextSizeMode { STANDARD, LARGE }
enum class AppLanguageMode { SYSTEM, PL, EN }

@Immutable
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val textSizeMode: AppTextSizeMode = AppTextSizeMode.STANDARD,
    val languageMode: AppLanguageMode = AppLanguageMode.SYSTEM,
    val myProfile: PartyInfo = PartyInfo(),
    val draft: CrashStatementDraft = CrashStatementDraft(),
    val sketch: CollisionSketchState = CollisionSketchState(),
    val checkedSosIds: Set<String> = emptySet(),
)

interface CrashReportPreferences {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setTextSizeMode(mode: AppTextSizeMode)
    suspend fun setLanguageMode(mode: AppLanguageMode)
    suspend fun setMyProfile(profile: PartyInfo)
    suspend fun setDraft(draft: CrashStatementDraft)
    suspend fun setSketch(sketch: CollisionSketchState)
    suspend fun toggleSosCheck(id: String)
}

object CrashReportJsonCodec {
    fun encodeParty(p: PartyInfo): String = JSONObject().apply {
        put("fullName", p.fullName)
        put("address", p.address)
        put("phone", p.phone)
        put("idOrLicenseNumber", p.idOrLicenseNumber)
        put("vehicleMakeModel", p.vehicleMakeModel)
        put("plateNumber", p.plateNumber)
        put("vin", p.vin)
        put("insurerName", p.insurerName)
        put("policyNumber", p.policyNumber)
        put("policyValidUntil", p.policyValidUntil)
    }.toString()

    fun decodeParty(raw: String?): PartyInfo {
        if (raw.isNullOrBlank()) return PartyInfo()
        return runCatching {
            val o = JSONObject(raw)
            partyFromJson(o)
        }.getOrDefault(PartyInfo())
    }

    fun encodeDraft(d: CrashStatementDraft): String = JSONObject().apply {
        put("template", d.template.name)
        put("dateIso", d.dateIso)
        put("timeHm", d.timeHm)
        put("location", d.location)
        put("witnessName", d.witnessName)
        put("witnessPhone", d.witnessPhone)
        put("culprit", JSONObject(encodeParty(d.culprit)))
        put("victim", JSONObject(encodeParty(d.victim)))
        put("damagedZones", JSONArray(d.damagedZones.toList()))
        put("circumstances", d.circumstances)
        put("policeCalled", d.policeCalled)
    }.toString()

    fun decodeDraft(raw: String?): CrashStatementDraft {
        if (raw.isNullOrBlank()) return CrashStatementDraft()
        return runCatching {
            val o = JSONObject(raw)
            val zonesArr = o.optJSONArray("damagedZones") ?: JSONArray()
            val zones = buildSet {
                for (i in 0 until zonesArr.length()) {
                    zonesArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            CrashStatementDraft(
                template = runCatching { StatementTemplate.valueOf(o.optString("template")) }
                    .getOrDefault(StatementTemplate.PL),
                dateIso = o.optString("dateIso").ifBlank { CrashStatementDraft().dateIso },
                timeHm = o.optString("timeHm").ifBlank { CrashStatementDraft().timeHm },
                location = o.optString("location"),
                witnessName = o.optString("witnessName"),
                witnessPhone = o.optString("witnessPhone"),
                culprit = o.optJSONObject("culprit")?.let(::partyFromJson) ?: PartyInfo(),
                victim = o.optJSONObject("victim")?.let(::partyFromJson) ?: PartyInfo(),
                damagedZones = zones,
                circumstances = o.optString("circumstances"),
                policeCalled = o.optBoolean("policeCalled", false),
            )
        }.getOrDefault(CrashStatementDraft())
    }

    fun encodeSketch(s: CollisionSketchState): String = JSONObject().apply {
        put("road", s.road.name)
        put("carA", JSONObject().apply {
            put("x", s.carA.x.toDouble())
            put("y", s.carA.y.toDouble())
            put("angleDeg", s.carA.angleDeg.toDouble())
        })
        put("carB", JSONObject().apply {
            put("x", s.carB.x.toDouble())
            put("y", s.carB.y.toDouble())
            put("angleDeg", s.carB.angleDeg.toDouble())
        })
        val strokesArr = JSONArray()
        s.strokes.forEach { stroke ->
            val ptsArr = JSONArray()
            stroke.forEach { pt ->
                ptsArr.put(JSONObject().apply {
                    put("x", pt.x.toDouble())
                    put("y", pt.y.toDouble())
                })
            }
            strokesArr.put(ptsArr)
        }
        put("strokes", strokesArr)
    }.toString()

    fun decodeSketch(raw: String?): CollisionSketchState {
        if (raw.isNullOrBlank()) return CollisionSketchState()
        return runCatching {
            val o = JSONObject(raw)
            val a = o.optJSONObject("carA")
            val b = o.optJSONObject("carB")
            val strokesArr = o.optJSONArray("strokes") ?: JSONArray()
            val strokes = buildList {
                for (i in 0 until strokesArr.length()) {
                    val pts = strokesArr.optJSONArray(i) ?: continue
                    val list = buildList {
                        for (j in 0 until pts.length()) {
                            val pt = pts.optJSONObject(j) ?: continue
                            add(SketchPoint(pt.optDouble("x", 0.5).toFloat(), pt.optDouble("y", 0.5).toFloat()))
                        }
                    }
                    if (list.isNotEmpty()) add(list)
                }
            }
            CollisionSketchState(
                road = runCatching { RoadPreset.valueOf(o.optString("road")) }
                    .getOrDefault(RoadPreset.STRAIGHT),
                carA = if (a != null) {
                    SketchCar(
                        x = a.optDouble("x", 0.34).toFloat().coerceIn(0.05f, 0.95f),
                        y = a.optDouble("y", 0.54).toFloat().coerceIn(0.05f, 0.95f),
                        angleDeg = a.optDouble("angleDeg", 0.0).toFloat(),
                    )
                } else {
                    CollisionSketchState().carA
                },
                carB = if (b != null) {
                    SketchCar(
                        x = b.optDouble("x", 0.64).toFloat().coerceIn(0.05f, 0.95f),
                        y = b.optDouble("y", 0.48).toFloat().coerceIn(0.05f, 0.95f),
                        angleDeg = b.optDouble("angleDeg", 0.0).toFloat(),
                    )
                } else {
                    CollisionSketchState().carB
                },
                strokes = strokes,
            )
        }.getOrDefault(CollisionSketchState())
    }

    private fun partyFromJson(o: JSONObject): PartyInfo = PartyInfo(
        fullName = o.optString("fullName"),
        address = o.optString("address"),
        phone = o.optString("phone"),
        idOrLicenseNumber = o.optString("idOrLicenseNumber"),
        vehicleMakeModel = o.optString("vehicleMakeModel"),
        plateNumber = o.optString("plateNumber"),
        vin = o.optString("vin"),
        insurerName = o.optString("insurerName"),
        policyNumber = o.optString("policyNumber"),
        policyValidUntil = o.optString("policyValidUntil"),
    )
}

private val Context.crashReportDataStore: DataStore<Preferences> by preferencesDataStore(name = "dynox_crashreport_prefs")

class DataStoreCrashReportPreferences(private val context: Context) : CrashReportPreferences {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val TEXT_SIZE = stringPreferencesKey("text_size_mode")
        val LANGUAGE = stringPreferencesKey("language_mode")
        val MY_PROFILE = stringPreferencesKey("my_profile_json")
        val DRAFT = stringPreferencesKey("statement_draft_json")
        val SKETCH = stringPreferencesKey("collision_sketch_json")
        val SOS_CHECKED = stringSetPreferencesKey("sos_checked_ids")
    }

    override val preferences: Flow<UserPreferences> = context.crashReportDataStore.data.map { p ->
        UserPreferences(
            themeMode = runCatching { AppThemeMode.valueOf(p[Keys.THEME].orEmpty()) }
                .getOrDefault(AppThemeMode.DARK),
            textSizeMode = runCatching { AppTextSizeMode.valueOf(p[Keys.TEXT_SIZE].orEmpty()) }
                .getOrDefault(AppTextSizeMode.STANDARD),
            languageMode = runCatching { AppLanguageMode.valueOf(p[Keys.LANGUAGE].orEmpty()) }
                .getOrDefault(AppLanguageMode.SYSTEM),
            myProfile = CrashReportJsonCodec.decodeParty(p[Keys.MY_PROFILE]),
            draft = CrashReportJsonCodec.decodeDraft(p[Keys.DRAFT]),
            sketch = CrashReportJsonCodec.decodeSketch(p[Keys.SKETCH]),
            checkedSosIds = p[Keys.SOS_CHECKED].orEmpty(),
        )
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.crashReportDataStore.edit { it[Keys.THEME] = mode.name }
    }

    override suspend fun setTextSizeMode(mode: AppTextSizeMode) {
        context.crashReportDataStore.edit { it[Keys.TEXT_SIZE] = mode.name }
    }

    override suspend fun setLanguageMode(mode: AppLanguageMode) {
        context.crashReportDataStore.edit { it[Keys.LANGUAGE] = mode.name }
    }

    override suspend fun setMyProfile(profile: PartyInfo) {
        context.crashReportDataStore.edit { it[Keys.MY_PROFILE] = CrashReportJsonCodec.encodeParty(profile) }
    }

    override suspend fun setDraft(draft: CrashStatementDraft) {
        context.crashReportDataStore.edit { it[Keys.DRAFT] = CrashReportJsonCodec.encodeDraft(draft) }
    }

    override suspend fun setSketch(sketch: CollisionSketchState) {
        context.crashReportDataStore.edit { it[Keys.SKETCH] = CrashReportJsonCodec.encodeSketch(sketch) }
    }

    override suspend fun toggleSosCheck(id: String) {
        context.crashReportDataStore.edit { prefs ->
            val next = prefs[Keys.SOS_CHECKED].orEmpty().toMutableSet()
            if (!next.add(id)) next.remove(id)
            prefs[Keys.SOS_CHECKED] = next
        }
    }
}

class InMemoryCrashReportPreferences(initial: UserPreferences = UserPreferences()) : CrashReportPreferences {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setThemeMode(mode: AppThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setTextSizeMode(mode: AppTextSizeMode) {
        state.value = state.value.copy(textSizeMode = mode)
    }

    override suspend fun setLanguageMode(mode: AppLanguageMode) {
        state.value = state.value.copy(languageMode = mode)
    }

    override suspend fun setMyProfile(profile: PartyInfo) {
        state.value = state.value.copy(myProfile = profile)
    }

    override suspend fun setDraft(draft: CrashStatementDraft) {
        state.value = state.value.copy(draft = draft)
    }

    override suspend fun setSketch(sketch: CollisionSketchState) {
        state.value = state.value.copy(sketch = sketch)
    }

    override suspend fun toggleSosCheck(id: String) {
        val next = state.value.checkedSosIds.toMutableSet()
        if (!next.add(id)) next.remove(id)
        state.value = state.value.copy(checkedSosIds = next)
    }
}
