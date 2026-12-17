package vn.edu.lumagallery.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Bộ icon nét mảnh, bo tròn, vẽ tay theo phong cách Material Symbols Rounded (24×24, nét 1.8).
 * Chỉ gồm icon dùng thật trong app, để APK nhỏ và không phụ thuộc thư viện icon lớn.
 */
object LumaIcons {
    private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float) =
        "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 -$r ${r}h-${w - 2 * r}a$r $r 0 0 1 -$r -${r}v-${h - 2 * r}a$r $r 0 0 1 $r -${r}z"

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 -${2 * r} 0z"

    private fun icon(name: String, vararg paths: String, filled: Boolean = false): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (p in paths) {
            if (filled) {
                b.addPath(addPathNodes(p), fill = SolidColor(Color.Black))
            } else {
                b.addPath(
                    addPathNodes(p), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }
        return b.build()
    }

    val Photos = icon("photos", rect(3f, 3f, 18f, 18f, 3.5f), "M3.5 16.5 8 12l4 4 3-3 5.5 5.5", circle(15.5f, 8.5f, 1.6f))
    val Collections = icon("collections", rect(7f, 3f, 14f, 14f, 2.5f), "M3.5 7.5V18a2.5 2.5 0 0 0 2.5 2.5h10.5")
    val Search = icon("search", circle(10.5f, 10.5f, 6.5f), "m15.5 15.5 5 5")
    val Heart = icon("heart", "M12 20s-7.5-4.6-7.5-10.3A4.2 4.2 0 0 1 12 7.2a4.2 4.2 0 0 1 7.5 2.5C19.5 15.4 12 20 12 20z")
    val HeartFilled = icon("heartFilled", "M12 20s-7.5-4.6-7.5-10.3A4.2 4.2 0 0 1 12 7.2a4.2 4.2 0 0 1 7.5 2.5C19.5 15.4 12 20 12 20z", filled = true)
    val Share = icon("share", "M12 3.5v11M7.5 8 12 3.5 16.5 8M5 12.5v5.5a2.5 2.5 0 0 0 2.5 2.5h9a2.5 2.5 0 0 0 2.5-2.5v-5.5")
    val AddToAlbum = icon("addToAlbum", rect(3.5f, 3.5f, 17f, 17f, 3.5f), "M12 8.5v7M8.5 12h7")
    val Trash = icon("trash", "M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 12.5h9l1-12.5")
    val Info = icon("info", circle(12f, 12f, 8.5f), "M12 11v5.5", circle(12f, 7.8f, 0.5f))
    val Back = icon("back", "M14.5 5.5 8 12l6.5 6.5")
    val More = icon("more", circle(12f, 5.5f, 1.2f), circle(12f, 12f, 1.2f), circle(12f, 18.5f, 1.2f))
    val Close = icon("close", "m6.5 6.5 11 11M17.5 6.5l-11 11")
    val Check = icon("check", "m6 12.5 4 4 8-9")
    val Play = icon("play", "M8 5.5v13l11-6.5z", filled = true)
    val Plus = icon("plus", "M12 5v14M5 12h14")
    val Video = icon("video", rect(3.5f, 6f, 12f, 12f, 2.5f), "m15.5 10.5 5-3v9l-5-3")
    val Screenshot = icon("screenshot", rect(6f, 2.5f, 12f, 19f, 2.5f), "M10 5.5h4")
    val Restore = icon("restore", "M4.5 12a7.5 7.5 0 1 0 2.2-5.3L4.5 9", "M4.5 4.5V9H9")
    val Folder = icon("folder", "M3.5 7.5a2 2 0 0 1 2-2h4l2 2h7a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2z")
    val BrokenImage = icon("brokenImage", rect(3f, 3f, 18f, 18f, 3.5f), "M3.5 16.5 8 12l3 3", "M13 11l3.5-3.5 4 4")
    val ZoomIn = icon("zoomIn", circle(10.5f, 10.5f, 6.5f), "m15.5 15.5 5 5", "M10.5 8v5M8 10.5h5")
    val ZoomOut = icon("zoomOut", circle(10.5f, 10.5f, 6.5f), "m15.5 15.5 5 5", "M8 10.5h5")
    val Select = icon("select", circle(12f, 12f, 8.5f), "m8.5 12 2.5 2.5 4.5-5")
}
