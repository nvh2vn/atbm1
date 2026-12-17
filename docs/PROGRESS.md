# Tiến độ

Cập nhật sau mỗi task. Trạng thái: ☐ chưa làm · ◐ đang làm · ☑ xong (đã kiểm chứng) · ✖ bị chặn.

## Phase R: UI/UX Research
- ☑ TR1–TR4: nghiên cứu, design system, interaction spec, screen spec, prototype, **CP-R đã duyệt 17/12/2026**.

## Phase 0: Bootstrap
- ☑ T00 khảo sát môi trường (DECISIONS D-003, D-004)
- ☑ T01 project + 2 flavor + 2 APK smoke. **Đã chạy thật (17/12/2026):** `assemble{Baseline,Optimized}{Debug,Release}` BUILD SUCCESSFUL; `test{Baseline,Optimized}DebugUnitTest` 1/1 pass mỗi flavor; `lint{Baseline,Optimized}Debug` BUILD SUCCESSFUL. APK release: `vn.edu.lumagallery.baseline` / `.optimized`, nhãn "Luma Baseline" / "Luma Optimized", minSdk 30, targetSdk 36, mỗi APK 1,23 MiB.
- ✖ **Chưa chạy trên thiết bị/emulator** (không có): cài đặt, mở app chưa được kiểm chứng.

## Blocker và câu hỏi mở
- **Không có thiết bị Android thật và không có emulator dùng được** (D-004). Cần để: chạy app, instrumented test, kiểm tra cử chỉ, benchmark. Đo chính thức bắt buộc máy thật.
- Deadline môn học: chưa biết.
