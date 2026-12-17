package vn.edu.lumagallery

import org.junit.Assert.assertTrue
import org.junit.Test

class PipelineFlavorTest {
    @Test
    fun pipelineIsOneOfTwoFlavors() {
        assertTrue(BuildConfig.PIPELINE == "baseline" || BuildConfig.PIPELINE == "optimized")
    }
}
