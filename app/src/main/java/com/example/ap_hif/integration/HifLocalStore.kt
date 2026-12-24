package com.example.ap_hif.integration

import android.content.Context
import com.example.ap_hif.core.HifCalibrationWeights
import com.example.ap_hif.core.HifFeedbackEvent
import com.example.ap_hif.core.HifIntentCategory
import com.example.ap_hif.fcx.FcxScenarioConfig
import com.example.ap_hif.ive.ActiveIntentSession
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% on-device private persistence for AP-HIF Phase 1 prototype.
 * Zero network calls, zero cloud uploads, and zero risk to existing Room v8 schema.
 */
object HifLocalStore {
    private const val PREFS_NAME = "hikmatix_ap_hif_prefs"
    private const val KEY_INTENT_JSON = "active_intent_json"
    private const val KEY_SELF_REPORT = "self_report_focus"
    private const val KEY_WEIGHTS_JSON = "calibration_weights_json"
    private const val KEY_SCENARIO_JSON = "fcx_scenario_json"
    private const val KEY_FEEDBACK_JSON = "feedback_events_json"

    fun loadIntoCoordinator(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val intent = runCatching {
            val raw = prefs.getString(KEY_INTENT_JSON, null) ?: return@runCatching null
            val o = JSONObject(raw)
            val cat = HifIntentCategory.entries.firstOrNull { it.code == o.optString("category") }
                ?: HifIntentCategory.STUDY
            ActiveIntentSession(
                id = o.optString("id", "intent_0"),
                category = cat,
                purposeNote = o.optString("purposeNote", cat.labelEn),
                startedAtMillis = o.optLong("startedAtMillis", 0L),
                expiresAtMillis = o.optLong("expiresAtMillis", 0L),
                overrideUntilMillis = o.optLong("overrideUntilMillis", 0L),
                completed = o.optBoolean("completed", false)
            )
        }.getOrNull()

        val selfReport = if (prefs.contains(KEY_SELF_REPORT)) {
            prefs.getInt(KEY_SELF_REPORT, 3).takeIf { it in 1..5 }
        } else null

        val weights = runCatching {
            val raw = prefs.getString(KEY_WEIGHTS_JSON, null) ?: return@runCatching null
            val o = JSONObject(raw)
            HifCalibrationWeights(
                weightU = o.optDouble("u", 0.35),
                weightS = o.optDouble("s", 0.25),
                weightF = o.optDouble("f", 0.20),
                weightD = o.optDouble("d", 0.20)
            ).normalized()
        }.getOrNull()

        val scenario = runCatching {
            val raw = prefs.getString(KEY_SCENARIO_JSON, null) ?: return@runCatching null
            val o = JSONObject(raw)
            FcxScenarioConfig(
                distractionReductionPercent = o.optDouble("reduction", 30.0),
                dailyFocusGainMinutes = o.optDouble("focusGain", 25.0),
                annualGoalHours = o.optDouble("goalHours", 300.0)
            )
        }.getOrNull()

        val feedback = runCatching {
            val raw = prefs.getString(KEY_FEEDBACK_JSON, null) ?: return@runCatching emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        HifFeedbackEvent(
                            timestampMillis = o.optLong("ts", 0L),
                            engine = o.optString("engine", "AES"),
                            feedbackType = o.optString("type", "HELPFUL"),
                            note = o.optString("note", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        HIFCoordinator.restoreState(
            savedIntent = intent,
            savedSelfReport = selfReport,
            savedWeights = weights,
            savedScenario = scenario,
            savedFeedback = feedback
        )
    }

    fun persistFromCoordinator(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        val intent = HIFCoordinator.getActiveIntentSnapshot()
        if (intent != null) {
            editor.putString(
                KEY_INTENT_JSON,
                JSONObject()
                    .put("id", intent.id)
                    .put("category", intent.category.code)
                    .put("purposeNote", intent.purposeNote)
                    .put("startedAtMillis", intent.startedAtMillis)
                    .put("expiresAtMillis", intent.expiresAtMillis)
                    .put("overrideUntilMillis", intent.overrideUntilMillis)
                    .put("completed", intent.completed)
                    .toString()
            )
        } else {
            editor.remove(KEY_INTENT_JSON)
        }

        val sr = HIFCoordinator.getSelfReportSnapshot()
        if (sr != null) editor.putInt(KEY_SELF_REPORT, sr) else editor.remove(KEY_SELF_REPORT)

        val w = HIFCoordinator.getWeightsSnapshot()
        editor.putString(
            KEY_WEIGHTS_JSON,
            JSONObject()
                .put("u", w.weightU)
                .put("s", w.weightS)
                .put("f", w.weightF)
                .put("d", w.weightD)
                .toString()
        )

        val sc = HIFCoordinator.getScenarioSnapshot()
        editor.putString(
            KEY_SCENARIO_JSON,
            JSONObject()
                .put("reduction", sc.distractionReductionPercent)
                .put("focusGain", sc.dailyFocusGainMinutes)
                .put("goalHours", sc.annualGoalHours)
                .toString()
        )

        val arr = JSONArray()
        HIFCoordinator.exportFeedbackSnapshot().takeLast(60).forEach { ev ->
            arr.put(
                JSONObject()
                    .put("ts", ev.timestampMillis)
                    .put("engine", ev.engine)
                    .put("type", ev.feedbackType)
                    .put("note", ev.note)
            )
        }
        editor.putString(KEY_FEEDBACK_JSON, arr.toString())
        editor.apply()
    }

    fun clearAll(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        HIFCoordinator.resetAll()
    }
}
