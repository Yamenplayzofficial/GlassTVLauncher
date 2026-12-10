
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** One launchable activity of an installed app. */
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
) {
    val key: String get() = "$packageName/$activityName"
}

/** A rendered app icon plus its dominant colour (used to tint the background). */
data class AppIcon(
    val image: ImageBitmap,
    val tint: Color,
)

private const val ICON_PX = 192

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val cache = LruCache<String, AppIcon>(300)

    /** Every installed app that has a launcher activity, sorted A-Z. */
    fun loadApps(): List<AppEntry> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val results = pm.queryIntentActivities(query, 0)
        return results
            .mapNotNull { info ->
                val ai = info.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) return@mapNotNull null
                AppEntry(ai.packageName, ai.name, info.loadLabel(pm).toString())
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
    }

    fun cachedIcon(app: AppEntry): AppIcon? = cache.get(app.key)

    /** Loads (and caches) the real icon of the app. Safe to call from a background thread. */
    fun icon(app: AppEntry): AppIcon {
        cache.get(app.key)?.let { return it }
        val bitmap: Bitmap = try {
            val drawable = pm.getActivityIcon(ComponentName(app.packageName, app.activityName))
            drawable.toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        } catch (e: Exception) {
            Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).apply {
                eraseColor(0xFF3A3A44.toInt())
            }
        }
        val result = AppIcon(bitmap.asImageBitmap(), dominantTint(bitmap))
        cache.put(app.key, result)
        return result
    }

    fun invalidate(packageName: String) {
        val prefix = "$packageName/"
        cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    /** True when this launcher is currently the device's HOME app. */
    fun isDefaultHome(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        @Suppress("DEPRECATION")
        val info = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName == context.packageName
    }

    private fun dominantTint(bitmap: Bitmap): Color {
        val pixel = Bitmap.createScaledBitmap(bitmap, 1, 1, true).getPixel(0, 0)
        val hsv = FloatArray(3)
        AColor.colorToHSV(pixel, hsv)
        hsv[1] = (hsv[1] * 1.25f).coerceAtMost(1f)
        hsv[2] = hsv[2].coerceIn(0.55f, 1f)
        return Color(AColor.HSVToColor(hsv))
    }
}

/** Starts the app. Returns false if it can no longer be launched. */
fun launchApp(context: Context, app: AppEntry): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = ComponentName(app.packageName, app.activityName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }
}
