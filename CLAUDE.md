# CLAUDE.md — Luma Gallery

Đồ án cuối kỳ môn Tối ưu phần mềm di động: **một codebase Android, hai APK** (`baseline`, `optimized`) có cùng UI/chức năng, khác pipeline quản lý bộ nhớ/tài nguyên; đo bằng công cụ ngoài.

## Đọc trước khi làm
1. `PLAN.md` (kế hoạch, phạm vi, phương pháp đo, checkpoint).
2. `docs/PROGRESS.md` (đang ở đâu), `docs/DECISIONS.md` (đã quyết gì).
3. UI: `docs/design/` (DESIGN_SYSTEM, INTERACTION_SPEC, SCREEN_SPEC) và prototype `docs/design/prototype/index.html`. CP-R đã duyệt, UI phải theo spec.

## Quy tắc cứng
- UI, token, animation, cử chỉ là **mã chung** (`app/src/main`). Flavor chỉ thay `ImagePipeline` và chính sách tài nguyên. Không rải `if (BuildConfig.PIPELINE ...)` trong UI.
- Baseline trung thực: không cố tình lỗi, không rò rỉ, không sleep; guard không được downsample.
- Không bịa số liệu, ảnh chụp, log. Không ghi PASS cho test chưa chạy. Dữ liệu giả để test tool phải gắn SYNTHETIC.
- Không thêm dashboard/RAM/FPS vào APK. Không quyền INTERNET. Không `MANAGE_EXTERNAL_STORAGE`.
- Đổi phạm vi, thiết kế, phương pháp đo, ngưỡng: **dừng và hỏi chủ dự án**. Mọi quyết định ghi vào `docs/DECISIONS.md`.
- Không commit keystore, `local.properties`, dataset, `results/`.

## Lệnh (Windows, PowerShell/Git Bash; thư mục gốc repo)
```powershell
.\gradlew.bat :app:assembleBaselineDebug :app:assembleOptimizedDebug
.\gradlew.bat :app:testBaselineDebugUnitTest :app:testOptimizedDebugUnitTest
.\gradlew.bat :app:lintBaselineDebug :app:lintOptimizedDebug
.\gradlew.bat :app:assembleBaselineRelease :app:assembleOptimizedRelease
```
- Cần `local.properties` với `sdk.dir` (đã gitignore). JDK 17. Gradle wrapper 9.9.4 (AGP 9.5.3 không chạy với 9.4.1).
- `compileSdk` 37.1 do thư viện Compose/AndroidX mới yêu cầu; `targetSdk` 36, `minSdk` 30.
- AGP 9 dùng Kotlin tích hợp; KGP 2.5.0 khai báo trong `buildscript` của `build.gradle.kts` gốc, phải khớp `kotlin` trong `gradle/libs.versions.toml`.

## Gói
`vn.edu.lumagallery` + hậu tố `.baseline` / `.optimized`.
