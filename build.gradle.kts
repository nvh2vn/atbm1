// AGP 9 có Kotlin tích hợp (mặc định KGP 2.2.10). Nâng KGP lên bản stable đã chọn.
// Lưu ý: buildscript{} không đọc được version catalog, nên phiên bản này phải khớp `kotlin` trong gradle/libs.versions.toml.
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.android.test) apply false
}
