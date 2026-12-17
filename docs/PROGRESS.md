# Tiến độ

Trạng thái: ☐ chưa làm · ◐ đang làm · ☑ xong **và đã kiểm chứng** (có lệnh/kết quả) · ◑ viết xong, biên dịch được, **chưa chạy trên thiết bị** · ✖ bị chặn.
Cập nhật 17/12/2026. Quy ước trung thực: chưa có thiết bị nên mọi thứ phụ thuộc thiết bị tối đa là ◑.

## Phase R: UI/UX Research
- ☑ Nghiên cứu, design system, interaction spec, screen spec, prototype; **CP-R đã duyệt**.

## Phase 0: Bootstrap
- ☑ Project, version catalog, 2 flavor, build 6 biến thể, JVM test, lint (DECISIONS D-003).

## Phase 1: Design system và media
- ☑ `core/designsystem` (màu, chữ, motion, theme, icon vector, component) biên dịch.
- ☑ `GridModel`, `SearchQuery`, `ByteBudget`, `ByteLruCache` có JVM test.
- ◑ `MediaStoreReader`, quyền, `MediaChangeObserver`, Room album, DataStore: biên dịch; **chưa chạy với MediaStore thật**.

## Phase 2: Ứng dụng đầy đủ (mã chung + Baseline)
- ◑ F01 Onboarding/quyền · F02 Thư viện theo thời gian · F03 chụm đổi mật độ · F04 trình xem + hero · F05 zoom · F06 vuốt đóng + predictive back
- ◑ F07 album thiết bị · F08 Bộ sưu tập + album ảo · F09 chọn nhiều + kéo chọn · F10 xóa/khôi phục/yêu thích/chia sẻ · F11 bảng thông tin
- ◑ F12 Năm·Tháng·Tất cả · F13 filmstrip · F14 scrubber · F15 video (Media3) · F16 tìm kiếm · F17 cài đặt · F18 trạng thái/accessibility cơ bản
- ☐ P2: F19 tile (O7), F20 khay đã chọn, F21 mosaic, F22 tùy biến Bộ sưu tập, F23 chỉnh sửa. Chưa làm do thời gian gấp.

## Phase 4: Optimized
- ◑ O1 O2 O3 O5 O6 (`OptimizedImagePipeline`), O4 (`PagedMediaLibrary`): biên dịch; phần thuần logic có JVM test (LRU, gate, key, config). **Chưa đo.**
- ☐ O7 tile theo vùng (P2).

## Phase 3: Công cụ đo
- ☑ Bộ sinh dữ liệu (D05 sinh thật, test đạt); schema manifest.
- ☑ Công cụ Python: parser, thống kê, kế hoạch cân bằng AB/BA, CSV 22 cột, report + biểu đồ; 15 test đạt bằng dữ liệu SYNTHETIC.
- ◑ `runner.py` (doctor, install/validate-fixtures, run): chỉ chạy được `--dry-run` và test; **chưa chạy với thiết bị**.
- ◑ Module Macrobenchmark (S01–S05, S08, S13, S14, S17): biên dịch; chưa chạy.
- ☐ Chưa có số liệu benchmark thật nào.

## Phase 5–7
- ◑ Tài liệu: ARCHITECTURE, OPTIMIZATION_LOG, TEST_MATRIX, EXPERIMENT_PROTOCOL, UX, HANDOVER.
- ☐ Báo cáo cuối kỳ, slide: chỉ viết được sau khi có số liệu thật.

## Blocker
- **Không có thiết bị Android thật và không có emulator dùng được** (D-004). Chủ dự án chọn "code tiếp, chưa chạy" (D-005).
  Cần cắm máy để: chạy thử và sửa lỗi, kiểm tra cử chỉ, đo benchmark.
