# Dataset thử nghiệm

Bộ dữ liệu **sinh bằng thủ tục** (seed cố định), không phải ảnh chụp thật. Ảnh khác nhau từng tệp (không nhân bản một ảnh).

| ID | Số lượng | Mục đích |
|---|---:|---|
| D00 | 0 | rỗng, đo khởi động |
| D01 | 100 | smoke |
| D02 | 1.000 | benchmark chính |
| D03 | 5.000 | stress |
| D04 | 10.000 | khả năng mở rộng (tùy dung lượng) |
| D05 | 28 ảnh + 3 video | EXIF xoay, PNG alpha, ảnh 50 MP, ảnh hỏng |
| D06 | 30–100 | xóa/khôi phục (dùng riêng, khôi phục trạng thái trước mỗi lượt) |

```powershell
py -3 dataset/generate.py --id D02 --count 1000 --seed 2026 --output fixtures/D02 --dry-run
py -3 dataset/generate.py --id D02 --count 1000 --seed 2026 --output fixtures/D02
py -3 dataset/generate.py --id D05 --edge --seed 2026 --output fixtures/D05
```

Thư mục thiết bị: `/sdcard/Pictures/LumaBench/<ID>/{Camera,Download,Zalo,Screenshots}`. Mỗi ảnh có EXIF `DateTimeOriginal` và mtime trùng ngày trong manifest.

- Cơ cấu D01–D04: 30% 1080p, 50% 12 MP, 20% khác (4K, dọc, 720p), JPEG chất lượng 85.
- Dung lượng ước lượng ~1 MB/ảnh; công cụ từ chối nếu ổ trống nhỏ hơn 1,5 lần ước lượng. **Kiểm tra dung lượng điện thoại trước khi đẩy 5k/10k ảnh.**
- Video (D05): sinh bằng `ffmpeg` (nếu có trong PATH): 3 clip H.264 720p 4 giây. Không có ffmpeg thì bỏ qua và S10 không chạy.
- Không commit dataset; chỉ commit script, schema và manifest mẫu.
