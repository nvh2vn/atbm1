package vn.edu.lumagallery.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/**
 * Package của app mục tiêu. Truyền bằng instrumentation argument `targetPackage`, ví dụ:
 *   -Pandroid.testInstrumentationRunnerArguments.targetPackage=vn.edu.lumagallery.baseline
 * Mặc định theo flavor đang build (tên package nối `.baseline`/`.optimized`).
 */
object Target {
    private val args get() = InstrumentationRegistry.getArguments()
    val packageName: String get() = args.getString("targetPackage") ?: error("Thiếu targetPackage")

    /** Cờ kỹ thuật cho ablation (chỉ build benchmark của flavor optimized đọc), ví dụ "O1,O2". */
    val opt: String? get() = args.getString("lumaOpt")

    /** Số lượt lặp (mặc định 7, theo PLAN mục 9.2). */
    val iterations: Int get() = args.getString("iterations")?.toIntOrNull() ?: 7

    /** Chế độ biên dịch giống nhau cho cả hai flavor (không profile, công bằng). */
    val compilation: CompilationMode = CompilationMode.None()
}

/** Ô ảnh/video hiển thị trong lưới (khớp content description trong PhotoTile). */
private val TILE = By.desc(java.util.regex.Pattern.compile("^(Ảnh|Video), .*"))

fun MacrobenchmarkScope.launchLibrary(extra: Map<String, String> = emptyMap()) {
    pressHome()
    startActivityAndWait { intent ->
        Target.opt?.let { intent.putExtra("lumaOpt", it) }
        extra.forEach { (k, v) -> intent.putExtra(k, v) }
    }
    // Chờ ô ảnh đầu tiên (hoặc trạng thái rỗng) rồi mới đo.
    device.wait(Until.hasObject(TILE), 10_000)
}

fun MacrobenchmarkScope.tiles(): List<UiObject2> = device.findObjects(TILE)

/** Vuốt lưới theo tọa độ tương đối vùng giữa màn hình (không dùng sleep ngẫu nhiên). */
fun MacrobenchmarkScope.flingGrid(direction: Direction, times: Int) {
    val w = device.displayWidth
    val h = device.displayHeight
    repeat(times) {
        val (y1, y2) = if (direction == Direction.DOWN) (h * 0.78).toInt() to (h * 0.22).toInt() else (h * 0.22).toInt() to (h * 0.78).toInt()
        device.swipe(w / 2, y1, w / 2, y2, 12)
    }
    device.waitForIdle()
}
