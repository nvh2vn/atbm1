# Nhật ký quyết định

Mỗi quyết định ghi: ngày, nội dung, lý do, hệ quả. Quyết định đảo ngược một quyết định cũ thì ghi rõ và liên kết.

## D-001 · 17/12/2026 · Duyệt CP-R (hướng thiết kế)
- **Quyết định:** chủ dự án duyệt toàn bộ đề xuất ở CP-R: hướng "Calm Canvas" + accent xanh ngọc; ảnh mới nhất ở trên cùng; tự viết `Modifier.zoomable`; hoãn decode khi cuộn nhanh thuộc O5 và chỉ có ở Optimized.
- **Lý do:** nghiên cứu ở docs/research/UI_UX_RESEARCH.md, prototype đã được kiểm tra.
- **Hệ quả:** UI chính thức được phép triển khai theo docs/design. Đổi phạm vi/thiết kế phải hỏi lại chủ dự án.

## D-002 · 17/12/2026 · Chế độ làm việc
- **Quyết định:** Claude làm tuần tự các phase tới khi có sản phẩm hoàn chỉnh; chỉ dừng hỏi chủ dự án khi cần thay đổi plan hoặc gặp blocker thực tế. Khối lượng công việc giữ nguyên; đo bằng công cụ ngoài, không có dashboard trong app.
- **Hệ quả:** các điểm dừng CP thông thường thay bằng báo cáo trong PROGRESS.md.

## D-003 · 17/12/2026 · Toolchain (Phase 0)
- Môi trường khảo sát: Windows 11, JDK Microsoft 17.0.20 (LTS), Python 3.12.10, git 2.55, Android SDK tại `%LOCALAPPDATA%\Android\Sdk` (platforms 36, 36.1, 37.0; build-tools 35–37; platform-tools; emulator; system image android-37.0 `google_apis_playstore_ps16k` x86_64), Gradle wrapper cache có 9.3.1 và 9.4.1. Không có `cmdline-tools`, không có AVD, **không có thiết bị thật đang kết nối**.
- Phiên bản dependency chọn theo Maven stable tra cứu ngày 17/12/2026 (xem `gradle/libs.versions.toml`); không dựa phỏng đoán.
- `compileSdk = 37.1` (AGP tự tải platform 37.1; Compose BOM 2026.12.00, Material3 1.5.0, core-ktx 1.20.0 yêu cầu ≥ 37/37.1), `targetSdk = 36`, `minSdk = 30`. compileSdk chỉ cho phép dùng API mới, không đổi hành vi runtime; hành vi runtime theo targetSdk. Package: `vn.edu.lumagallery` + hậu tố `.baseline` / `.optimized`.
- **Gradle 9.9.4** (AGP 9.5.3 không chạy với 9.4.1: `NoClassDefFoundError ProjectTypeBinding`). AGP 9 có Kotlin tích hợp, KGP nâng lên 2.5.0 qua `buildscript` classpath. AGP 9 tắt `resValues` mặc định nên bật `buildFeatures.resValues`.

## D-004 · 17/12/2026 · Thiết bị chạy/đo
- `adb devices` không có thiết bị. Không có AVD. System image `android-37.0 google_apis_playstore_ps16k x86_64` trong SDK **chỉ là thư mục rỗng** (cài dở, chỉ có `.installer`), không có `cmdline-tools` nên không có `sdkmanager`/`avdmanager`. WHPX dùng được (`emulator -accel-check`). RAM máy phát triển 7,3 GB.
- Hệ quả: chưa thể chạy app, test cử chỉ, instrumented test hay benchmark. Cần quyết định của chủ dự án (xem PROGRESS.md, Blocker).

## D-005 · 17/12/2026 · Không có thiết bị, thời gian gấp
- **Quyết định của chủ dự án:** "cứ code tiếp, chưa chạy"; phạm vi giữ nguyên, không chỉnh gì; thời gian gấp.
- **Hệ quả (trung thực):** mọi thứ phụ thuộc thiết bị (chạy app, cử chỉ, animation, quyền, instrumented test, benchmark) **chưa được kiểm chứng**. Mỗi task chỉ được ghi ☑ khi đã chạy được thật (build, JVM unit test, lint). Phần chưa chạy trên máy ghi rõ "chưa kiểm chứng trên thiết bị" trong PROGRESS.md. Không có số liệu benchmark nào được tạo ra khi chưa đo thật.
- Thứ tự ưu tiên khi gấp: lõi (P0, O1/O2/O4/O5/O6) → công cụ benchmark → P1 → P2.

## D-006 · 17/12/2026 · Chi tiết triển khai khác chữ trong plan (cùng hành vi người dùng)
- **Điều hướng và hero:** không dùng Navigation Compose / `SharedTransitionLayout`. Viewer là overlay trong cùng cây Compose với lưới; hero và vuốt-xuống-đóng tự animate theo bounds của ô (cách đã kiểm chứng trong prototype). Lý do: kiểm soát liên tục theo ngón tay, ít bề mặt API chưa thể thử trên máy. UX giống INTERACTION_SPEC I4/I7. Predictive back dùng `PredictiveBackHandler`.
- **Bitmap:** cả hai flavor dùng `ImageDecoder.ALLOCATOR_SOFTWARE`, ARGB_8888, để byteCount tính được cho LRU và giống nhau giữa hai bản (hardware bitmap có thể là nghiên cứu riêng sau).
- **Guard Baseline:** giới hạn decode đồng thời (4), từ chối ảnh có bitmap dự kiến > 128 MiB (placeholder lỗi, đếm), và trần tổng byte bitmap đang được giữ = `largeMemoryClass` MiB (request chờ khi vượt). Không downsample.
