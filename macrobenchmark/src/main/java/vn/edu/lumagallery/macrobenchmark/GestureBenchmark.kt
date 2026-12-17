package vn.edu.lumagallery.macrobenchmark

import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Các kịch bản tương tác của INTERACTION_SPEC cần UiAutomator (đa chạm): S05, S08 (chụm), S13, S14, S17.
 * CHƯA CHẠY TRÊN THIẾT BỊ: chỉ đã biên dịch.
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class GestureBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    private fun measure(name: String, block: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit) = rule.measureRepeated(
        packageName = Target.packageName,
        metrics = listOf(FrameTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Max)),
        compilationMode = Target.compilation,
        iterations = Target.iterations,
        startupMode = StartupMode.COLD,
        setupBlock = { launchLibrary() },
        measureBlock = block,
    )

    /** S05: mở 30 ảnh liên tiếp, vuốt 3 lần mỗi ảnh, quay lại. */
    @Test fun s05_openAndSwipe() = measure("s05") {
        repeat(30) { i ->
            val t = tiles()
            if (t.isEmpty()) return@repeat
            t[i % minOf(6, t.size)].click()
            device.waitForIdle()
            repeat(3) { device.swipe(device.displayWidth * 85 / 100, device.displayHeight / 2, device.displayWidth * 15 / 100, device.displayHeight / 2, 12) }
            device.pressBack()
            device.waitForIdle()
        }
    }

    /** S08: chụm đổi mật độ 3→5→7→5→3→1→3 (hai ngón, chụm vào = lưới dày hơn). */
    @Test fun s08_pinchDensity() = measure("s08") {
        val grid = device.findObject(By.scrollable(true)) ?: return@measure
        grid.setGestureMargin(device.displayWidth / 8)
        repeat(2) { grid.pinchClose(0.5f, 800) }   // 3→5→7
        repeat(2) { grid.pinchOpen(0.5f, 800) }    // 7→5→3
        grid.pinchOpen(0.5f, 800)                  // 3→1
        grid.pinchClose(0.5f, 800)                 // 1→3
    }

    /** S13: hero mở và đóng bằng nút back, 30 ảnh. */
    @Test fun s13_heroOpenClose() = measure("s13") {
        repeat(30) { i ->
            val t = tiles()
            if (t.isEmpty()) return@repeat
            t[i % t.size].click()
            device.waitForIdle()
            device.pressBack()
            device.waitForIdle()
        }
    }

    /** S14: mở ảnh rồi vuốt xuống để đóng, 50 lần. */
    @Test fun s14_swipeDownDismiss() = measure("s14") {
        repeat(50) {
            tiles().firstOrNull()?.click()
            device.waitForIdle()
            val w = device.displayWidth; val h = device.displayHeight
            device.swipe(w / 2, (h * 0.35).toInt(), w / 2, (h * 0.85).toInt(), 20)
            device.waitForIdle()
        }
    }

    /** S17: vuốt ngang nhanh qua 50 ảnh trong trình xem. */
    @Test fun s17_viewerFastSwipe() = measure("s17") {
        tiles().firstOrNull()?.click()
        device.waitForIdle()
        repeat(50) { device.swipe(device.displayWidth * 9 / 10, device.displayHeight / 2, device.displayWidth / 10, device.displayHeight / 2, 8) }
        device.pressBack()
    }
}
