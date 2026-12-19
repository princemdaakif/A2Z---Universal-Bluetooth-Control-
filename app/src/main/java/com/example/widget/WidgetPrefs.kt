package com.example.widget

import android.content.Context
import android.graphics.Color

enum class WidgetTheme(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    TRANSLUCENT("Glass")
}

data class WidgetStyleConfig(
    val theme: WidgetTheme = WidgetTheme.DARK,
    val accentHex: String = "#2DD4BF",
    val opacityPct: Int = 92
) {
    val accentColorInt: Int
        get() = runCatching { Color.parseColor(accentHex) }.getOrDefault(Color.parseColor("#2DD4BF"))

    val bgColorInt: Int
        get() {
            val base = when (theme) {
                WidgetTheme.DARK -> Color.parseColor("#171A21")
                WidgetTheme.LIGHT -> Color.parseColor("#F3F4F6")
                WidgetTheme.TRANSLUCENT -> Color.parseColor("#0F1115")
            }
            val effectiveOpacity = if (theme == WidgetTheme.TRANSLUCENT) {
                opacityPct.coerceIn(15, 75)
            } else {
                opacityPct.coerceIn(30, 100)
            }
            val alpha = ((effectiveOpacity / 100f) * 255).toInt().coerceIn(0, 255)
            return Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base))
        }

    val borderColorInt: Int
        get() = when (theme) {
            WidgetTheme.DARK -> Color.argb(180, 0x24, 0x29, 0x33)
            WidgetTheme.LIGHT -> Color.argb(180, 0xD1, 0xD5, 0xDB)
            WidgetTheme.TRANSLUCENT -> Color.argb(90, 255, 255, 255)
        }

    val primaryTextInt: Int
        get() = if (theme == WidgetTheme.LIGHT) Color.parseColor("#0F1115") else Color.parseColor("#F3F4F6")

    val secondaryTextInt: Int
        get() = if (theme == WidgetTheme.LIGHT) Color.parseColor("#4B5563") else Color.parseColor("#9CA3AF")
}

object WidgetPrefs {
    private const val PREF_NAME = "a2z_widget_prefs"
    val ACCENT_CHOICES = listOf(
        "#2DD4BF" to "Teal",
        "#3B82F6" to "Blue",
        "#A78BFA" to "Violet",
        "#34D399" to "Emerald",
        "#F59E0B" to "Amber"
    )

    fun save(context: Context, appWidgetId: Int, config: WidgetStyleConfig) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("theme_$appWidgetId", config.theme.name)
            .putString("accent_$appWidgetId", config.accentHex)
            .putInt("opacity_$appWidgetId", config.opacityPct)
            .apply()
    }

    fun load(context: Context, appWidgetId: Int, defaultTheme: WidgetTheme = WidgetTheme.DARK): WidgetStyleConfig {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val themeName = prefs.getString("theme_$appWidgetId", defaultTheme.name) ?: defaultTheme.name
        val theme = runCatching { WidgetTheme.valueOf(themeName) }.getOrDefault(defaultTheme)
        val accent = prefs.getString("accent_$appWidgetId", "#2DD4BF") ?: "#2DD4BF"
        val defaultOpacity = if (defaultTheme == WidgetTheme.TRANSLUCENT) 52 else 92
        val opacity = prefs.getInt("opacity_$appWidgetId", defaultOpacity)
        return WidgetStyleConfig(theme, accent, opacity)
    }

    fun delete(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("theme_$appWidgetId")
            .remove("accent_$appWidgetId")
            .remove("opacity_$appWidgetId")
            .apply()
    }
}
