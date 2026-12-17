package vn.edu.lumagallery.macrobenchmark

import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** S03 và S04: cuộn lưới. Đếm số lần vuốt cố định để cùng lượng thao tác ở hai flavor. */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun s03_scrollGrid() = rule.measureRepeated(
        packageName = Target.packageName,
        metrics = listOf(FrameTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Max)),
        compilationMode = Target.compilation,
        iterations = Target.iterations,
        startupMode = StartupMode.COLD,
        setupBlock = { launchLibrary() },
    ) {
        flingGrid(Direction.DOWN, 40)
    }

    /** Cuộn xuống 10, quay lại 10, lặp 3 lần: đo tải lại ảnh khi quay về (cache). */
    @Test fun s04_scrollBackAndForth() = rule.measureRepeated(
        packageName = Target.packageName,
        metrics = listOf(FrameTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Max)),
        compilationMode = Target.compilation,
        iterations = Target.iterations,
        startupMode = StartupMode.COLD,
        setupBlock = { launchLibrary() },
    ) {
        repeat(3) { flingGrid(Direction.DOWN, 10); flingGrid(Direction.UP, 10) }
    }
}
