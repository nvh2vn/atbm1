package vn.edu.lumagallery.macrobenchmark

import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.MemoryUsageMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** S01 (cold) và S02 (warm): TTID và TTFD. `reportFullyDrawn()` được gọi khi ô ảnh đầu tiên có ảnh (hoặc thư viện rỗng). */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun s01_coldStartup() = rule.measureRepeated(
        packageName = Target.packageName,
        metrics = listOf(StartupTimingMetric(), MemoryUsageMetric(MemoryUsageMetric.Mode.Last)),
        compilationMode = Target.compilation,
        iterations = Target.iterations,
        startupMode = StartupMode.COLD,
    ) {
        pressHome()
        startActivityAndWait { intent -> Target.opt?.let { intent.putExtra("lumaOpt", it) } }
    }

    @Test fun s02_warmStartup() = rule.measureRepeated(
        packageName = Target.packageName,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = Target.compilation,
        iterations = Target.iterations,
        startupMode = StartupMode.WARM,
    ) {
        pressHome()
        startActivityAndWait { intent -> Target.opt?.let { intent.putExtra("lumaOpt", it) } }
    }
}
