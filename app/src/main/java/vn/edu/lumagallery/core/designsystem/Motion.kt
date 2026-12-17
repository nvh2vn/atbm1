package vn.edu.lumagallery.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/** Token chuyển động (docs/design/DESIGN_SYSTEM.md mục 7). Giá trị tự đặt, chỉnh được. */
object LumaMotion {
    val easeStandard = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

    fun <T> springStandard() = spring<T>(dampingRatio = 0.85f, stiffness = 380f)
    fun <T> springSnappy() = spring<T>(dampingRatio = 0.9f, stiffness = 700f)
    fun <T> springBounce() = spring<T>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 500f)

    const val HERO_MS = 320
    const val HERO_CLOSE_MS = 280
    const val FADE_MS = 120
    const val QUALITY_CROSSFADE_MS = 150
    const val CHROME_MS = 180
    const val DENSITY_MS = 240
    const val PRESS_SCALE = 0.96f
    const val SELECT_INSET = 0.90f

    /** Ngưỡng vuốt xuống để đóng: 15% chiều cao hoặc vận tốc > 1200 dp/s. */
    const val DISMISS_FRACTION = 0.15f
    const val DISMISS_VELOCITY_DP = 1200f

    /** Vận tốc cuộn (px/s) coi là "cuộn nhanh". */
    const val FAST_SCROLL_PX_PER_SEC = 6000f
}
