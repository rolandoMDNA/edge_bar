package com.jok3r.edgebar

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

enum class AppCategory(val title: String) {
    FAVORITES("Favoritos"),
    COMMUNICATION("Social"),
    TOOLS("Herramientas"),
    GAMES("Juegos")
}

data class AppInfo(
    val name: String,
    val packageName: String,
    val icon: ImageBitmap
)

class AppRepository(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("edgebar_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_RIGHT_EDGE = "is_right_edge"
        private const val KEY_Y_POSITION = "y_position"

        // Personalización de Barra Lateral (Ancho, Alto, Menú y Colores)
        private const val KEY_HANDLE_WIDTH = "handle_width"
        private const val KEY_HANDLE_HEIGHT = "handle_height"
        private const val KEY_MENU_WIDTH = "menu_width"
        private const val KEY_HANDLE_OPACITY = "handle_opacity"
        private const val KEY_USE_THEME_COLOR = "use_theme_color"
        private const val KEY_CUSTOM_BAR_COLOR = "custom_bar_color"

        // Isla Dinámica
        private const val KEY_DYNAMIC_ISLAND = "dynamic_island_enabled"
        private const val KEY_ISLAND_X = "island_x"
        private const val KEY_ISLAND_Y = "island_y"
        private const val KEY_ISLAND_WIDTH = "island_width"
        private const val KEY_ISLAND_HEIGHT = "island_height"

        // Individual Dynamic Island Feature Toggles
        private const val KEY_FEATURE_MEDIA = "island_feature_media"
        private const val KEY_FEATURE_CALLS = "island_feature_calls"
        private const val KEY_FEATURE_NOTIFICATIONS = "island_feature_notifications"
        private const val KEY_FEATURE_BATTERY = "island_feature_battery"
        private const val KEY_FEATURE_RINGER = "island_feature_ringer"
        private const val KEY_FEATURE_TIMER = "island_feature_timer"
        private const val KEY_FEATURE_HEADSET = "island_feature_headset"
        private const val KEY_FEATURE_FOLLOW_CUTOUT = "island_feature_follow_cutout"
    }

    fun getIsRightEdge(): Boolean = prefs.getBoolean(KEY_IS_RIGHT_EDGE, true)
    fun saveIsRightEdge(value: Boolean) = prefs.edit().putBoolean(KEY_IS_RIGHT_EDGE, value).apply()

    fun getYPosition(): Int = prefs.getInt(KEY_Y_POSITION, 300)
    fun saveYPosition(value: Int) = prefs.edit().putInt(KEY_Y_POSITION, value).apply()

    // Dimensiones y Color de la Barra Lateral
    fun getHandleWidth(): Int = prefs.getInt(KEY_HANDLE_WIDTH, 14)
    fun saveHandleWidth(value: Int) = prefs.edit().putInt(KEY_HANDLE_WIDTH, value).apply()

    fun getHandleHeight(): Int = prefs.getInt(KEY_HANDLE_HEIGHT, 80)
    fun saveHandleHeight(value: Int) = prefs.edit().putInt(KEY_HANDLE_HEIGHT, value).apply()

    fun getMenuWidth(): Int = prefs.getInt(KEY_MENU_WIDTH, 76)
    fun saveMenuWidth(value: Int) = prefs.edit().putInt(KEY_MENU_WIDTH, value).apply()

    fun getHandleOpacity(): Float = prefs.getFloat(KEY_HANDLE_OPACITY, 0.85f)
    fun saveHandleOpacity(value: Float) = prefs.edit().putFloat(KEY_HANDLE_OPACITY, value).apply()

    fun getUseThemeColor(): Boolean = prefs.getBoolean(KEY_USE_THEME_COLOR, true)
    fun saveUseThemeColor(value: Boolean) = prefs.edit().putBoolean(KEY_USE_THEME_COLOR, value).apply()

    fun getCustomBarColor(): Long = prefs.getLong(KEY_CUSTOM_BAR_COLOR, 0xFF4285F4L)
    fun saveCustomBarColor(value: Long) = prefs.edit().putLong(KEY_CUSTOM_BAR_COLOR, value).apply()

    // Isla Dinámica
    fun getIsDynamicIslandEnabled(): Boolean = prefs.getBoolean(KEY_DYNAMIC_ISLAND, true)
    fun saveIsDynamicIslandEnabled(value: Boolean) = prefs.edit().putBoolean(KEY_DYNAMIC_ISLAND, value).apply()

    fun getIslandX(): Int = prefs.getInt(KEY_ISLAND_X, 0)
    fun saveIslandX(value: Int) = prefs.edit().putInt(KEY_ISLAND_X, value).apply()

    fun getIslandY(): Int = prefs.getInt(KEY_ISLAND_Y, 0)
    fun saveIslandY(value: Int) = prefs.edit().putInt(KEY_ISLAND_Y, value).apply()

    fun getIslandWidth(): Int = prefs.getInt(KEY_ISLAND_WIDTH, 120)
    fun saveIslandWidth(value: Int) = prefs.edit().putInt(KEY_ISLAND_WIDTH, value).apply()

    fun getIslandHeight(): Int = prefs.getInt(KEY_ISLAND_HEIGHT, 36)
    fun saveIslandHeight(value: Int) = prefs.edit().putInt(KEY_ISLAND_HEIGHT, value).apply()

    // Feature Toggles
    fun getFeatureMedia(): Boolean = prefs.getBoolean(KEY_FEATURE_MEDIA, true)
    fun saveFeatureMedia(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_MEDIA, value).apply()

    fun getFeatureCalls(): Boolean = prefs.getBoolean(KEY_FEATURE_CALLS, true)
    fun saveFeatureCalls(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_CALLS, value).apply()

    fun getFeatureNotifications(): Boolean = prefs.getBoolean(KEY_FEATURE_NOTIFICATIONS, true)
    fun saveFeatureNotifications(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_NOTIFICATIONS, value).apply()

    fun getFeatureBattery(): Boolean = prefs.getBoolean(KEY_FEATURE_BATTERY, true)
    fun saveFeatureBattery(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_BATTERY, value).apply()

    fun getFeatureRinger(): Boolean = prefs.getBoolean(KEY_FEATURE_RINGER, true)
    fun saveFeatureRinger(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_RINGER, value).apply()

    fun getFeatureTimer(): Boolean = prefs.getBoolean(KEY_FEATURE_TIMER, true)
    fun saveFeatureTimer(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_TIMER, value).apply()

    fun getFeatureHeadset(): Boolean = prefs.getBoolean(KEY_FEATURE_HEADSET, true)
    fun saveFeatureHeadset(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_HEADSET, value).apply()

    fun getFeatureFollowCutout(): Boolean = prefs.getBoolean(KEY_FEATURE_FOLLOW_CUTOUT, true)
    fun saveFeatureFollowCutout(value: Boolean) = prefs.edit().putBoolean(KEY_FEATURE_FOLLOW_CUTOUT, value).apply()

    fun getSelectedPackages(category: AppCategory): List<String> {
        val key = "selected_apps_${category.name}"
        val raw = prefs.getString(key, null) ?: return emptyList()
        return if (raw.isEmpty()) emptyList() else raw.split(",").filter { it.isNotEmpty() }
    }

    fun saveSelectedPackages(category: AppCategory, packages: List<String>) {
        val key = "selected_apps_${category.name}"
        prefs.edit().putString(key, packages.joinToString(",")).apply()
    }

    fun getInstalledApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveInfos.mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo.packageName
            val name = resolveInfo.loadLabel(pm).toString()
            val drawable = resolveInfo.loadIcon(pm)
            val bitmap = drawableToBitmap(drawable)
            AppInfo(name = name, packageName = pkg, icon = bitmap.asImageBitmap())
        }.sortedBy { it.name.lowercase() }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 48
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 48
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
