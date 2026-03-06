package com.jksalcedo.root.tabletmode

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class DpiPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("dpi_switcher", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TARGET_SW_DP = "target_sw_dp"
        private const val KEY_TARGET_PW_DP = "target_pd_dp"
        private const val KEY_TARGET_PACKAGES = "target_packages"

        const val DEFAULT_TARGET_SW_DP = 600
    }

    var targetSmallestWidthDp: Int
        get() = prefs.getInt(KEY_TARGET_SW_DP, DEFAULT_TARGET_SW_DP)
        set(value) = prefs.edit { putInt(KEY_TARGET_SW_DP, value) }

    var targetPhoneDensity: Int
        get() = prefs.getInt(KEY_TARGET_PW_DP, 399)
        set(value) = prefs.edit { putInt(KEY_TARGET_PW_DP, value) }

    var targetPackages: Set<String>
        get() = prefs.getStringSet(KEY_TARGET_PACKAGES, setOf("com.brave.browser")) ?: emptySet()
        set(value) = prefs.edit { putStringSet(KEY_TARGET_PACKAGES, value) }
}
