# Luma Gallery

Ứng dụng thư viện ảnh Android (Kotlin + Jetpack Compose) dùng làm đề tài **"Nghiên cứu và thực nghiệm các kỹ thuật tối ưu bộ nhớ và tài nguyên trong ứng dụng thư viện ảnh"**. Một codebase build ra hai APK cài song song: **Luma Baseline** và **Luma Optimized**.

Xem [PLAN.md](PLAN.md) để biết phạm vi và phương pháp, [docs/PROGRESS.md](docs/PROGRESS.md) để biết tiến độ.

## Build
Yêu cầu: JDK 17, Android SDK (đặt `sdk.dir` trong `local.properties`).

```powershell
.\gradlew.bat :app:assembleBaselineDebug :app:assembleOptimizedDebug
```

APK nằm ở `app/build/outputs/apk/<flavor>/<buildType>/`.
