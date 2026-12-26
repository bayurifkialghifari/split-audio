package com.karuhundeveloper.splitaudio.core

import android.content.Context
import com.karuhundeveloper.splitaudio.engine.AppRule
import com.karuhundeveloper.splitaudio.engine.FocusAction
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import org.json.JSONArray
import org.json.JSONObject

/** Persists user preferences and per-app audio rules only. Session logs stay in memory. */
class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadInputTarget(): InputTarget =
        runCatching { InputTarget.valueOf(prefs.getString(KEY_INPUT_TARGET, "").orEmpty()) }
            .getOrDefault(InputTarget.AUTO)

    fun saveInputTarget(target: InputTarget) {
        prefs.edit().putString(KEY_INPUT_TARGET, target.name).apply()
    }

    fun loadPreferredOutput(): OutputTarget =
        runCatching { OutputTarget.valueOf(prefs.getString(KEY_PREFERRED_OUTPUT, "").orEmpty()) }
            .getOrDefault(OutputTarget.BLUETOOTH)

    fun savePreferredOutput(target: OutputTarget) {
        prefs.edit().putString(KEY_PREFERRED_OUTPUT, target.name).apply()
    }

    fun loadCaptureOutput(): OutputTarget =
        runCatching { OutputTarget.valueOf(prefs.getString(KEY_CAPTURE_OUTPUT, "").orEmpty()) }
            .getOrDefault(OutputTarget.SPEAKER)

    fun saveCaptureOutput(target: OutputTarget) {
        prefs.edit().putString(KEY_CAPTURE_OUTPUT, target.name).apply()
    }

    fun loadAutoApplyOnStart(): Boolean = prefs.getBoolean(KEY_AUTO_APPLY, true)

    fun saveAutoApplyOnStart(value: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_APPLY, value).apply()
    }

    fun loadRules(): Map<String, AppRule> {
        val raw = prefs.getString(KEY_RULES, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            buildMap {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val pkg = obj.optString("pkg").takeIf { it.isNotBlank() } ?: continue
                    val focus = runCatching {
                        FocusAction.valueOf(obj.optString("focus"))
                    }.getOrDefault(FocusAction.ALLOW)
                    val output = runCatching {
                        OutputTarget.valueOf(obj.optString("output"))
                    }.getOrDefault(OutputTarget.SYSTEM)
                    val capture = obj.optBoolean("capture", false)
                    val rule = AppRule(
                        packageName = pkg,
                        focusAction = focus,
                        outputTarget = output,
                        captureReroute = capture,
                    )
                    if (rule.hasCustomRule) put(pkg, rule)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveRules(rules: Map<String, AppRule>) {
        val array = JSONArray()
        rules.values
            .filter { it.hasCustomRule }
            .sortedBy { it.packageName }
            .forEach { rule ->
                array.put(
                    JSONObject()
                        .put("pkg", rule.packageName)
                        .put("focus", rule.focusAction.name)
                        .put("output", rule.outputTarget.name)
                        .put("capture", rule.captureReroute),
                )
            }
        prefs.edit().putString(KEY_RULES, array.toString()).apply()
    }

    fun loadReleaseCache(): String = prefs.getString(KEY_RELEASE_CACHE, "").orEmpty()

    fun saveReleaseCache(json: String) {
        prefs.edit().putString(KEY_RELEASE_CACHE, json).apply()
    }

    companion object {
        private const val PREFS_NAME = "splitaudio_prefs"
        private const val KEY_INPUT_TARGET = "input_target"
        private const val KEY_PREFERRED_OUTPUT = "preferred_output"
        private const val KEY_CAPTURE_OUTPUT = "capture_output"
        private const val KEY_AUTO_APPLY = "auto_apply_on_start"
        private const val KEY_RULES = "app_rules_json"
        private const val KEY_RELEASE_CACHE = "release_cache_json"
    }
}
