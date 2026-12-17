package vn.edu.lumagallery.app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import vn.edu.lumagallery.BuildConfig
import vn.edu.lumagallery.flavor.FlavorBindings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (BuildConfig.BUILD_TYPE == "benchmark") {
            // Chỉ build đo mới nhận cờ kỹ thuật. Ghi cấu hình thực tế để runner lưu cùng kết quả.
            FlavorBindings.applyBenchmarkConfig(intent.getStringExtra(EXTRA_OPT))
            Log.i(TAG, "config=${FlavorBindings.describeConfig()}")
            if (intent.getBooleanExtra(EXTRA_CLEAR_CACHE, false)) {
                // Điều kiện "app-disk-cold": chỉ xóa cache thumbnail do app sinh, không đụng ảnh gốc.
                val c = (application as LumaApp).container
                kotlinx.coroutines.runBlocking { c.pipeline.clearDiskCache() }
                Log.i(TAG, "disk cache cleared")
            }
        }
        FullyDrawn.register { reportFullyDrawn() }
        val container = (application as LumaApp).container
        setContent { AppRoot(container, this) }
    }

    private companion object {
        const val EXTRA_OPT = "lumaOpt"
        const val EXTRA_CLEAR_CACHE = "lumaClearCache"
        const val TAG = "LumaBench"
    }
}
