package com.kadhafi.volumeedge

import android.content.Context

/**
 * Stores user preferences for the floating volume shortcut.
 */
class PrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isServiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_ENABLED, value).apply()

    var buttonStyle: String
        get() = prefs.getString(KEY_BUTTON_STYLE, STYLE_EDGE_HANDLE) ?: STYLE_EDGE_HANDLE
        set(value) = prefs.edit().putString(KEY_BUTTON_STYLE, value).apply()

    var isRightSide: Boolean
        get() = prefs.getBoolean(KEY_RIGHT_SIDE, true)
        set(value) = prefs.edit().putBoolean(KEY_RIGHT_SIDE, value).apply()

    var yPercent: Float
        get() = prefs.getFloat(KEY_Y_PERCENT, DEFAULT_Y_PERCENT).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat(KEY_Y_PERCENT, value.coerceIn(0f, 1f)).apply()

    var xPercent: Float
        get() = prefs.getFloat(KEY_X_PERCENT, DEFAULT_X_PERCENT).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat(KEY_X_PERCENT, value.coerceIn(0f, 1f)).apply()

    var handleHeightDp: Int
        get() = prefs.getInt(KEY_HANDLE_HEIGHT_DP, DEFAULT_HEIGHT_DP)
        set(value) = prefs.edit().putInt(KEY_HANDLE_HEIGHT_DP, value).apply()

    var handleAlphaPercent: Int
        get() = prefs.getInt(KEY_HANDLE_ALPHA_PERCENT, DEFAULT_ALPHA_PERCENT)
        set(value) = prefs.edit().putInt(KEY_HANDLE_ALPHA_PERCENT, value).apply()

    companion object {
        private const val PREFS_NAME = "volume_edge_prefs"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_BUTTON_STYLE = "button_style"
        private const val KEY_RIGHT_SIDE = "right_side"
        private const val KEY_Y_PERCENT = "y_percent"
        private const val KEY_X_PERCENT = "x_percent"
        private const val KEY_HANDLE_HEIGHT_DP = "handle_height_dp"
        private const val KEY_HANDLE_ALPHA_PERCENT = "handle_alpha_percent"

        const val STYLE_EDGE_HANDLE = "edge_handle"
        const val STYLE_EDGE_TAB = "edge_tab"
        const val STYLE_FLOATING_BUBBLE = "floating_bubble"

        const val DEFAULT_Y_PERCENT = 0.35f
        const val DEFAULT_X_PERCENT = 0.85f
        const val DEFAULT_HEIGHT_DP = 110
        const val DEFAULT_ALPHA_PERCENT = 75
    }
}
