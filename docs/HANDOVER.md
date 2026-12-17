# Bàn giao

## Có gì
| Thành phần | Vị trí | Trạng thái |
|---|---|---|
| Mã nguồn app (Compose) | `app/` | biên dịch, JVM test và lint đạt; **chưa chạy trên thiết bị** |
| Hai APK | `app/build/outputs/apk/<flavor>/<buildType>/` | build được; `release` ký bằng keystore cục bộ `signing/` (ngoài Git) |
| Công cụ benchmark | `benchmark/` | test bằng dữ liệu SYNTHETIC đạt; **chưa chạy với thiết bị thật** |
| Macrobenchmark | `macrobenchmark/` | biên dịch được; chưa chạy |
| Bộ sinh dữ liệu | `dataset/` | chạy thật, test đạt |
| Thiết kế | `docs/research`, `docs/design` | CP-R đã duyệt |

## Build
```powershell
.\gradlew.bat :app:assembleBaselineRelease :app:assembleOptimizedRelease
```
Cần JDK 17, Android SDK (file `local.properties` có `sdk.dir`), Gradle wrapper 9.9.4 (tự tải). Ký release: tạo `keystore.properties` và keystore (xem `app/build.gradle.kts`);
không có thì dùng khóa debug.

## Việc còn lại và cần thiết bị
1. Cắm điện thoại Android 11+ (USB debugging), chạy `py -3 benchmark/runner.py doctor`.
2. Cài hai APK, mở thử: kiểm tra quyền, lưới, chụm, mở ảnh, vuốt đóng, zoom, filmstrip, scrubber, kéo chọn, album, tìm kiếm, xóa/yêu thích. **Sửa lỗi nếu có** (mã chưa từng chạy).
3. Theo `docs/EXPERIMENT_PROTOCOL.md`: pilot → đóng băng → đo chính thức → `report.py`.
4. Điền kết quả thật vào `docs/OPTIMIZATION_LOG.md` (cột "Kết quả đo"), quyết định giữ/bỏ từng kỹ thuật (đặc biệt O3).
5. Viết báo cáo/slide sau khi có số liệu (đề cương ở PLAN mục 12). Không viết kết luận trước khi đo.

## Không nên làm
Không đưa keystore, `local.properties`, dataset, `results/` lên Git. Không gắn số liệu SYNTHETIC vào báo cáo.
