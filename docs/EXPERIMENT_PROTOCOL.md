# Quy trình thực nghiệm

Chi tiết phương pháp ở PLAN mục 7–9. Tài liệu này là bản rút gọn để chạy.

## Điều kiện bắt buộc
- **Điện thoại Android thật** (Android 11+), cắm USB, bật USB debugging; ưu tiên có thêm máy RAM 3–4 GB. Không chạy đo chính thức trên emulator.
- Hai APK build type `benchmark` (R8, không debuggable, `profileable`), cùng commit, ký cùng khóa.
- Dataset tự sinh, cài vào `/sdcard/Pictures/LumaBench/<ID>`, không đụng ảnh cá nhân; kiểm tra `validate-fixtures` đạt.
- Pin ≥ 50%, nhiệt độ pin < 38 °C, không sạc nhanh, độ sáng/chế độ nguồn cố định, tắt tác vụ nền hợp lệ. Không root, không tắt bảo vệ nhiệt.

## Lệnh
```powershell
py -3 -m pip install -r benchmark/requirements.txt
.\gradlew.bat :app:assembleBaselineBenchmark :app:assembleOptimizedBenchmark
py -3 dataset/generate.py --id D02 --count 1000 --seed 2026 --output fixtures/D02
py -3 benchmark/runner.py doctor --serial SERIAL
py -3 benchmark/runner.py install-fixtures --dataset fixtures/D02 --serial SERIAL --yes
py -3 benchmark/runner.py validate-fixtures --dataset fixtures/D02 --serial SERIAL
copy benchmark\config.example.json benchmark\config.local.json   # sửa deviceSerial
py -3 benchmark/runner.py run --config benchmark/config.local.json --dry-run
py -3 benchmark/runner.py run --config benchmark/config.local.json
py -3 benchmark/report.py --input results/RUN_ID --output results/RUN_ID/report
```
Macrobenchmark (số liệu khung hình/khởi động chính thức), từng flavor:
```powershell
.\gradlew.bat :macrobenchmark:connectedBaselineBenchmarkAndroidTest "-Pandroid.testInstrumentationRunnerArguments.targetPackage=vn.edu.lumagallery.baseline"
.\gradlew.bat :macrobenchmark:connectedOptimizedBenchmarkAndroidTest "-Pandroid.testInstrumentationRunnerArguments.targetPackage=vn.edu.lumagallery.optimized"
```
Ablation (build benchmark của Optimized): đặt `"optConfig": "O1"`, `"O1,O2"`, … trong config; runner truyền `--es lumaOpt`.

## Quy tắc
1. Pilot 2–3 lượt để chỉnh thời gian; **không gộp pilot vào kết quả**. Chính thức 7 lượt hợp lệ mỗi flavor (cân bằng AB/BA theo seed) + 1 warm-up bị loại.
2. Lấy mẫu PSS ở lượt riêng với đo khung hình; ghi overhead lấy mẫu (`sample_cmd_mean_s`).
3. Crash/ANR/OOM là kết quả, được ghi lại, không retry để che. Chỉ loại lượt theo quy tắc định trước (ADB ngắt, cập nhật nền có bằng chứng).
4. Đóng băng mã và cấu hình trước khi đo chính thức; đổi mã thì đo lại cả hai flavor.
5. Báo cáo: median, IQR, min–max, n; giảm % = (median B − median O) / median B × 100; N/A không tính; trục biểu đồ bắt đầu từ 0.
6. `dumpsys gfxinfo` chỉ để đối chiếu chéo; số khung hình chính thức lấy từ Macrobenchmark `FrameTimingMetric`.
