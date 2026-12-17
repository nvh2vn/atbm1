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
- `compileSdk = 36`, `targetSdk = 36`, `minSdk = 30` (đã chốt ở plan). Package: `vn.edu.lumagallery` + hậu tố `.baseline` / `.optimized`.

## D-004 · 17/12/2026 · Thiết bị đo
- Chưa có thiết bị Android thật kết nối. Đây là blocker cho Phase 3 và 6 (đo chính thức). Phát triển và test chức năng tiếp tục trên emulator nếu tạo được. Xem PROGRESS.md.
