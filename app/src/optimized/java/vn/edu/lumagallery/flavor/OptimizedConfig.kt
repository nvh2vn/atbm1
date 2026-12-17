package vn.edu.lumagallery.flavor

/**
 * Cờ bật/tắt từng kỹ thuật của Optimized, dùng cho ablation (PLAN 6.9).
 * Bản `release` luôn dùng [ALL]. Chỉ build `benchmark` được phép đổi qua intent extra `lumaOpt` (xem [parse]).
 */
data class OptimizedConfig(
    val targetSizeDecode: Boolean = true,   // O1
    val memoryCache: Boolean = true,        // O2
    val singleFlight: Boolean = true,       // O2
    val diskCache: Boolean = true,          // O3
    val pagedMetadata: Boolean = true,      // O4
    val scheduling: Boolean = true,         // O5
    val adaptiveTrim: Boolean = true,       // O6
    val workers: Int = 2,
    val diskBytes: Long = 64L * 1024 * 1024,
) {
    /** Chuỗi ngắn ghi vào log/trace để runner lưu lại cấu hình thực tế. */
    fun describe(): String = buildList {
        if (targetSizeDecode) add("O1")
        if (memoryCache) add("O2mem")
        if (singleFlight) add("O2sf")
        if (diskCache) add("O3")
        if (pagedMetadata) add("O4")
        if (scheduling) add("O5")
        if (adaptiveTrim) add("O6")
    }.joinToString(",").ifEmpty { "none" }

    companion object {
        val ALL = OptimizedConfig()

        /**
         * "O1,O2,O3" → chỉ bật các kỹ thuật liệt kê; "all" hoặc null → tất cả; "none" → tắt hết.
         * O2 bật cả bộ nhớ đệm và single-flight.
         */
        fun parse(spec: String?): OptimizedConfig {
            if (spec == null || spec.equals("all", ignoreCase = true)) return ALL
            val set = spec.split(',').map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
            return OptimizedConfig(
                targetSizeDecode = "O1" in set,
                memoryCache = "O2" in set,
                singleFlight = "O2" in set,
                diskCache = "O3" in set,
                pagedMetadata = "O4" in set,
                scheduling = "O5" in set,
                adaptiveTrim = "O6" in set,
            )
        }
    }
}
