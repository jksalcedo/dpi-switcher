package com.jksalcedo.root.tabletmode

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

@SuppressLint("AccessibilityPolicy")
class DpiSwitcherService : AccessibilityService() {

    private lateinit var prefs: DpiPreferences
    private var isTabletMode = false
    private var physicalWidthPx = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = DpiPreferences(this)
        physicalWidthPx = getPhysicalWidthPx()
        Log.d(TAG, "Service connected, physical width: ${physicalWidthPx}px")
    }

    @Suppress("DEPRECATION")
    private fun getPhysicalWidthPx(): Int {
        val metrics = DisplayMetrics()
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        return minOf(metrics.widthPixels, metrics.heightPixels)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName || packageName in IGNORED_PACKAGES) return

        if (packageName in prefs.targetPackages) {
            applyTabletMetrics()
        } else {
            applyPhoneMetrics()
        }
    }

    companion object {
        private const val TAG = "DpiSwitcher"

        private val IGNORED_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.inputmethod.latin",
            "com.google.android.permissioncontroller"
        )
    }

    private fun applyTabletMetrics() {
        if (isTabletMode || physicalWidthPx == 0) return
        val targetSwDp = prefs.targetSmallestWidthDp
        val density = physicalWidthPx * 160 / targetSwDp
        exec("wm density $density")
        isTabletMode = true
        Log.d(TAG, "Tablet mode: density=$density (${targetSwDp}dp on ${physicalWidthPx}px)")
    }

    private fun applyPhoneMetrics() {
        if (!isTabletMode) return
        val phoneDensity = prefs.targetPhoneDensity
        exec("wm density $phoneDensity")
        isTabletMode = false
        Log.d(TAG, "Reset to phone metrics")
    }

    private fun exec(command: String) {
        try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        } catch (e: Exception) {
            Log.e(TAG, "Root command failed: $command", e)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        if (isTabletMode) {
            exec("wm density reset")
            isTabletMode = false
        }
    }
}
