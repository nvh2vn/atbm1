# Nhật ký tối ưu

> **Trung thực về bằng chứng:** chưa có thiết bị nên **chưa có trace/profiler/benchmark nào**. Các "bottleneck" dưới đây là
> **giả thuyết dựa trên tính toán** (không phải số đo). Cột "Kết quả đo" để trống cho tới khi có số liệu thật theo EXPERIMENT_PROTOCOL.
> Không kỹ thuật nào được coi là "có hiệu quả" khi chưa đo; kỹ thuật không có lợi sẽ bị bỏ khỏi cấu hình final và ghi lý do.

Ví dụ tính toán (PLAN 6.2): bitmap 4000×3000 ARGB_8888 = 48.000.000 byte (45,78 MiB); 300×225 = 270.000 byte (0,257 MiB).

| # | Kỹ thuật | Cài đặt | Giả thuyết (chưa kiểm chứng) | Đánh đổi | Kiểm thử đã chạy | Kết quả đo |
|---|---|---|---|---|---|---|
| O1 | Giải mã theo kích thước đích | `Decoding.decodeImage(target)` + `ImageKeys` bucket (128…4096) | RAM mỗi ô giảm từ ~46 MiB xuống ~0,3 MiB ở 12 MP; ít GC | thêm một lần giải mã khi đổi bucket | JVM: bucket, decodeBox, fitWithin | — |
| O2 | LRU theo byte + single-flight | `BitmapLruCache` (`ByteLruCache`), `OptimizedImagePipeline.load` | cuộn lại không giải mã lại; request trùng không làm hai lần | tốn RAM cache (trần min(2×màn hình, 15% memoryClass)) | JVM: LRU (4), ByteBudget (4) | — |
| O3 | Cache thumbnail đĩa | `DiskThumbCache` (64 MiB, ghi nguyên tử, LRU theo mtime) | khởi động nguội nhanh hơn | encode + ghi đĩa; **có thể không có lợi vì ảnh nguồn đã cục bộ** → phải đo, nếu không lợi thì tắt | chưa có (cần thiết bị) | — |
| O4 | Metadata theo trang | `PagedMediaLibrary` (chỉ mục gọn + trang 200, LRU 4.000) | mở app nhanh, ít RAM metadata | vẫn đọc 2 cột của toàn bộ thư viện; ô có thể trống ngắn khi cuộn rất nhanh | chưa có (cần MediaStore thật) | — |
| O5 | Lập lịch ưu tiên + hoãn khi cuộn nhanh | `PriorityGate` (2 worker, VISIBLE > NEIGHBOR > PREFETCH, mới trước), `ScrollHint` | ít bão request khi kéo scrubber/cuộn nhanh | ảnh xuất hiện chậm hơn một nhịp khi cuộn nhanh | JVM: thứ tự ưu tiên, hủy waiter (2) | — |
| O6 | Thích ứng bộ nhớ | `trimMemory` (UI_HIDDEN → 50%, MODERATE → 25%, CRITICAL → xóa) | ít bị kill khi nền | tải lại sau khi quay lại | chưa có (cần thiết bị) | — |
| O7 | Tile theo vùng (P2) | **chưa làm** | cho ảnh 50 MP | — | — | — |

## Baseline (đối chứng)
Giải mã gốc bằng `ImageDecoder`, trần 4 decode đồng thời, từ chối ảnh dự kiến > 128 MiB (không downsample), trần tổng byte đang giữ = `largeMemoryClass`,
không cache dùng chung, không cache đĩa, bỏ qua `ScrollHint`. Mỗi lần guard từ chối được đếm (`PipelineStats.guardRejections`).

## Câu hỏi nghiên cứu còn mở (cần số liệu)
- Đóng góp riêng của từng O (ablation O1, O1+O2, …) trên D02.
- Disk cache có đáng không.
- Ngưỡng 6000 px/s của `ScrollHint` có hợp lý trên máy thật không.
