# Kiến trúc

Một project Android, hai APK. UI, token thiết kế, animation, cử chỉ là **mã chung** (`app/src/main`). Mỗi flavor chỉ cung cấp
`FlavorBindings` (điểm duy nhất chọn cài đặt) cho pipeline ảnh và thư viện metadata.

```text
app/src/main/java/vn/edu/lumagallery/
  app/            LumaApp, AppContainer (DI thủ công), AppRoot (lắp ráp màn hình), MainActivity,
                  MediaAccess (quyền), MediaActions (xóa/yêu thích/chia sẻ qua hộp thoại hệ thống), FullyDrawn
  core/model/     MediaItem, MediaRef, ImageRequest/ImageResult/ImageLease, ScrollHint, PipelineStats
  core/designsystem/  Color, Type, Motion, Theme, Icons, components/ (PhotoTile, FloatingBars, Scrubber, Common, ImageLoading)
  core/util/      Dates (định dạng ngày tiếng Việt cố định)
  data/media/     MediaFilter, MediaLibrary (hợp đồng), MediaStoreReader, MediaChangeObserver
  data/local/     Room (album ảo), DataStore (cài đặt)
  image/common/   ImagePipeline (hợp đồng), Decoding, ByteBudget, ByteLruCache
  feature/        library (MediaGrid, GridModel, LibraryScreen), viewer (ViewerOverlay, ViewerPage, Filmstrip, InfoSheet),
                  collections, search, settings, onboarding
app/src/baseline/…/flavor/   BaselineImagePipeline, BaselineMediaLibrary, FlavorBindings
app/src/optimized/…/flavor/  OptimizedImagePipeline (+ ImageKeys, BitmapLruCache, DiskThumbCache, PriorityGate, OptimizedConfig),
                             PagedMediaLibrary, FlavorBindings
macrobenchmark/   Macrobenchmark + UiAutomator (đo startup, khung hình, bộ nhớ)
benchmark/        Công cụ PC (Python): adb, parser, runner, report
dataset/          Bộ sinh dữ liệu thử nghiệm
```

## Hợp đồng giữa UI và flavor

- UI phát `ImageRequest(media, widthPx, heightPx, purpose, priority)` và `ScrollHint`; nhận `ImageLease` (đóng khi không còn hiển thị).
  Baseline được phép bỏ qua `purpose`, `priority`, `ScrollHint`; Optimized dùng chúng.
- UI đọc metadata qua `MediaLibrary`: `state` (chỉ mục gọn: id + ngày), `peek(position)`, `ensure(range)`, `loadTick`.
  Baseline nạp toàn bộ metadata một lần; Optimized chỉ giữ chỉ mục và nạp theo trang 200 mục (LRU 4.000 mục).
- Không có `if (flavor)` trong UI. Build `benchmark` của Optimized đọc cờ kỹ thuật từ intent extra `lumaOpt` (ablation).

## Luồng chính

1. `MainActivity` → `AppRoot` → kiểm tra quyền → Onboarding hoặc `MainShell`.
2. `MainShell` giữ trạng thái tab, chế độ xem, mức cột, chọn nhiều, ngăn xếp album, thư viện (Ảnh, Yêu thích), trình xem.
3. `MediaGrid`: `GridModel` (phẳng: header + ô) dựng từ chỉ mục gọn; chụm đổi mật độ giữ ô neo; kéo chọn dãy + tự cuộn; scrubber.
4. Trình xem là overlay cùng cây Compose: hero bằng bounds ô (lấy từ `TileRegistry`), `HorizontalPager`, zoom/pan/vuốt xuống tự viết,
   predictive back, filmstrip, bảng thông tin. Xem DECISIONS D-006.

## Quyền và riêng tư

Không `INTERNET`, không `MANAGE_EXTERNAL_STORAGE`. Đọc media qua MediaStore/ContentResolver. Thay đổi MediaStore chỉ qua
`createTrashRequest`/`createDeleteRequest`/`createFavoriteRequest` (hộp thoại hệ thống). Cache thumbnail ở thư mục cache riêng của app.
