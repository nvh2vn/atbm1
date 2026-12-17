# Luma Gallery

Ứng dụng thư viện ảnh Android (Kotlin + Jetpack Compose) cho đề tài **"Nghiên cứu và thực nghiệm các kỹ thuật tối ưu bộ nhớ và tài nguyên trong ứng dụng thư viện ảnh trên nền tảng Android"**.
Một codebase build ra hai APK cài song song: **Luma Baseline** và **Luma Optimized** (cùng giao diện và chức năng, khác pipeline quản lý ảnh/bộ nhớ). Đo bằng công cụ ngoài, không có bảng đo trong app.

> **Trạng thái trung thực:** mã đã biên dịch, JVM test và lint đạt. Do chưa có thiết bị, **app chưa từng được chạy** và **chưa có số liệu benchmark nào**. Xem [docs/PROGRESS.md](docs/PROGRESS.md) và [docs/TEST_MATRIX.md](docs/TEST_MATRIX.md).

- Kế hoạch và phương pháp: [PLAN.md](PLAN.md)
- Thiết kế: [docs/research/UI_UX_RESEARCH.md](docs/research/UI_UX_RESEARCH.md), [docs/design/](docs/design/), prototype [docs/design/prototype/index.html](docs/design/prototype/index.html)
- Kiến trúc: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · Tối ưu: [docs/OPTIMIZATION_LOG.md](docs/OPTIMIZATION_LOG.md) · Quy trình đo: [docs/EXPERIMENT_PROTOCOL.md](docs/EXPERIMENT_PROTOCOL.md) · Bàn giao: [docs/HANDOVER.md](docs/HANDOVER.md)

## Build
Yêu cầu: JDK 17, Android SDK (đặt `sdk.dir` trong `local.properties`).

```powershell
.\gradlew.bat :app:assembleBaselineDebug :app:assembleOptimizedDebug
.\gradlew.bat :app:testBaselineDebugUnitTest :app:testOptimizedDebugUnitTest
.\gradlew.bat :app:lintBaselineDebug :app:lintOptimizedDebug
```

APK nằm ở `app/build/outputs/apk/<flavor>/<buildType>/`. Build type: `debug`, `release`, `benchmark` (như release nhưng `profileable`, nhận cờ kỹ thuật qua intent).

## Công cụ đo (Python)
```powershell
py -3 -m pip install -r benchmark/requirements.txt
py -3 -m pytest benchmark/tests
py -3 benchmark/runner.py --help
```
