package com.team13.naengteol.data

// 담당: 윤정민 (1번) — 선택한 재료와 직접 추가한 재료를 휴대폰에 저장
// 앱을 껐다 켜도 그대로 남아 있게 SharedPreferences에 저장해요.

import android.content.Context

object IngredientStore {
    private const val PREFS_NAME = "naengteol_prefs"
    private const val KEY_SELECTED = "selected_ingredients"
    private const val KEY_CUSTOM = "custom_ingredients"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 마지막으로 선택한 재료 */
    fun loadSelected(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_SELECTED, emptySet())?.toSet() ?: emptySet()

    fun saveSelected(context: Context, selected: Set<String>) {
        prefs(context).edit().putStringSet(KEY_SELECTED, HashSet(selected)).apply()
    }

    /** 사용자가 직접 추가한 재료 (추가한 순서대로) */
    fun loadCustom(context: Context): List<String> =
        (prefs(context).getString(KEY_CUSTOM, "") ?: "")
            .split("\n")
            .filter { it.isNotBlank() }

    fun saveCustom(context: Context, custom: List<String>) {
        prefs(context).edit().putString(KEY_CUSTOM, custom.joinToString("\n")).apply()
    }
}
