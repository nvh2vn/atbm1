# Ma trận kiểm thử

Cập nhật 17/12/2026. ☑ = đã chạy và đạt (có lệnh); ☐ = chưa chạy; ✖ = chưa thể chạy (cần thiết bị).

## Đã chạy
| Loại | Lệnh | Kết quả |
|---|---|---|
| Build 6 biến thể (baseline/optimized × debug/release/benchmark) | `.\gradlew.bat :app:assemble…` | ☑ thành công |
| Build Macrobenchmark | `.\gradlew.bat :macrobenchmark:assembleBaselineBenchmark` | ☑ thành công (chỉ biên dịch) |
| JVM unit, flavor Baseline | `:app:testBaselineDebugUnitTest` | ☑ 22 test, 0 lỗi |
| JVM unit, flavor Optimized | `:app:testOptimizedDebugUnitTest` | ☑ 33 test, 0 lỗi |
| Lint | `:app:lintBaselineDebug :app:lintOptimizedDebug` | ☑ không lỗi |
| Python (dataset, parser, runner, report) | `py -3 -m pytest benchmark/tests` | ☑ 15 test, 0 lỗi |
| Sinh D05 thật (ffmpeg có sẵn) | `py -3 dataset/generate.py --id D05 --edge …` | ☑ 34 tệp gồm 3 video |

Các test JVM bao phủ: `GridModel` (nhóm, tiêu đề, ánh xạ vị trí), `SearchQuery`, `ByteLruCache`, `ByteBudget`, `PriorityGate`,
`ImageKeys`, `OptimizedConfig`, tính toán byte bitmap. Test parser dùng mẫu **SYNTHETIC** viết theo định dạng AOSP (chưa có log thiết bị thật).

## Chưa chạy (cần thiết bị hoặc emulator)
| Hạng mục | Lý do chưa chạy |
|---|---|
| Cài đặt và mở app | không có thiết bị/emulator (DECISIONS D-004) |
| Quyền: cấp/từ chối/giới hạn/thu hồi | cần thiết bị |
| Cử chỉ: chụm mật độ, hero, vuốt đóng, predictive back, zoom, kéo chọn, scrubber, filmstrip | cần thiết bị; mã đã biên dịch nhưng chưa thử |
| Truy vấn MediaStore (`MediaStoreReader`), đổi media, `createTrashRequest`… | cần MediaStore thật |
| Video (Media3), EXIF, thumbnail video | cần thiết bị |
| Instrumented/UI test, parity ảnh chụp màn hình hai flavor | cần thiết bị |
| Accessibility (TalkBack, font 200%), landscape, light/dark trên máy | cần thiết bị |
| `benchmark/runner.py` (doctor, install/validate fixtures, run) | cần thiết bị; mới chạy `--dry-run` và test bằng dữ liệu SYNTHETIC |
| Macrobenchmark | cần thiết bị |
| Toàn bộ benchmark chính thức, ablation, biểu đồ | cần thiết bị; **chưa có số liệu nào** |

## Checklist thủ công khi có máy (UI quality gate, SCREEN_SPEC)
Light/Dark, font 200%, ngang, TalkBack; không cắt chữ, không chồng thanh hệ thống; hai flavor cho ảnh chụp màn hình giống nhau (trừ nhãn).
