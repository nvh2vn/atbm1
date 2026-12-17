# Design System: Luma Gallery, "Calm Canvas"

> Phiên bản 1.0, 17/12/2026. Trạng thái: **chờ duyệt (CP-R)**.
> Cơ sở: [UI_UX_RESEARCH.md](../research/UI_UX_RESEARCH.md) mục 12.

## 1. Nguyên tắc

1. **Ảnh là canvas.** Chrome chiếm tối đa 10% diện tích khi duyệt, 0% khi xem ảnh ở chế độ tập trung.
2. **Lớp mỏng, nổi, yên tĩnh.** Thanh điều hướng và thanh hành động là viên thuốc nổi. Nền tonal đặc, không blur thời gian thực.
3. **Chuyển động bám tay.** Animation theo vị trí ngón khi có cử chỉ, theo spring khi thả tay. Không có animation trang trí chạy liên tục.
4. **Một accent.** Màu chỉ dùng để báo trạng thái (đang chọn, yêu thích, đang hoạt động). Mọi thứ khác dùng neutral.
5. **Parity.** Mọi token, component và animation là mã chung `core/designsystem`. Flavor không được override.

## 2. Màu

Triển khai bằng `MaterialTheme(colorScheme = lumaLight/lumaDark)` với bảng màu tự định nghĩa. **Không dùng dynamic color** (Material You), vì màu sẽ đổi theo hình nền máy, làm screenshot và video demo khác nhau giữa các máy.

| Token | Light | Dark | Dùng cho |
|---|---|---|---|
| `bg` | `#FAFAF9` | `#0B0C0C` | nền màn hình, nền lưới |
| `surface` | `#FFFFFF` | `#161818` | thẻ album, sheet |
| `surfaceContainer` | `#EFEFEC` | `#1E2120` | placeholder ô ảnh, chip |
| `chrome` | `#FFFFFF` @ 92% | `#1A1C1C` @ 92% | thanh nổi |
| `chromeStroke` | `#000000` @ 8% | `#FFFFFF` @ 10% | viền 1px của thanh nổi |
| `onBg` | `#151716` | `#ECEDEB` | chữ chính |
| `onBgMuted` | `#5D6361` | `#9AA19E` | chữ phụ, số lượng |
| `accent` | `#0F8C7E` | `#3CC9B5` | trạng thái chọn, tab đang mở, nút chính |
| `onAccent` | `#FFFFFF` | `#00201C` | chữ trên accent |
| `favorite` | `#E5484D` | `#FF6369` | tim yêu thích |
| `danger` | `#C62828` | `#FF6B6B` | xóa |
| `scrimTop` / `scrimBottom` | `#FAFAF9` 95% → 0%, icon `onBg` | `#000000` 55% → 0%, icon trắng | gradient sau chrome trình xem; ở chế độ tập trung chrome ẩn, nền đen |
| `viewerBg` | `#FFFFFF` (chrome hiện) / `#000000` (tập trung) | `#000000` | nền trình xem |

Tương phản: chữ `onBg` trên `bg` ≥ 12:1. `onBgMuted` ≥ 4,5:1. `accent` trên `bg` ≥ 3:1 (chỉ dùng cho icon và chữ ≥ 16sp đậm).

## 3. Typography

Font hệ thống (Roboto / Google Sans tùy máy, qua `FontFamily.Default`). Không nhúng font để giữ APK nhỏ và giống nhau.

| Token | Size / line | Weight | Dùng cho |
|---|---|---|---|
| `displayTitle` | 32 / 38 | 700 | tiêu đề lớn đầu tab ("Ảnh", "Bộ sưu tập") |
| `title` | 20 / 26 | 600 | tiêu đề thanh trên khi thu gọn, tiêu đề sheet |
| `sectionMonth` | 22 / 28 | 700 | tiêu đề tháng ("Tháng 12, 2026") |
| `sectionDay` | 15 / 20 | 600 | tiêu đề ngày ("Thứ Bảy, 14 thg 12") |
| `body` | 15 / 22 | 400 | nội dung |
| `label` | 13 / 18 | 500 | nút, chip, tab |
| `caption` | 12 / 16 | 400 | số lượng, metadata phụ |
| `badge` | 11 / 14 | 600, tabular | thời lượng video trên ô |

Hỗ trợ font scaling tới 200%: tiêu đề tách dòng, không cắt chữ. Badge trên ô ảnh không scale quá 130% (tránh che ảnh), các chữ khác scale đầy đủ.

## 4. Spacing, kích thước, bo góc

- Lưới 4dp. Token: `xs 4`, `s 8`, `m 12`, `l 16`, `xl 24`, `xxl 32`.
- Lề nội dung chữ: **16dp**.
- Khoảng cách giữa ô ảnh: **2dp** ở 1 và 3 cột, **1dp** ở 5 và 7 cột. Lưới tràn viền (không có lề trái phải).
- Vùng chạm tối thiểu **48×48dp**.
- Bo góc: ô ảnh lưới **0**. Thẻ album **16dp**. Ảnh trong dải thumbnail **6dp**. Sheet **28dp** (góc trên). Thanh nổi **bo tròn hoàn toàn**. Chip **full**.
- Chiều cao thanh nổi: **56dp**, cách mép dưới 12dp + inset điều hướng hệ thống.

## 5. Icon

- **Material Symbols Rounded**, weight 300 (thường) / 500 (đang chọn), grade 0, optical size 24. Giấy phép Apache-2.0.
- Chỉ đóng gói các icon dùng thật dưới dạng vector drawable (không nhúng cả font icon), để APK nhỏ.
- Không dùng SF Symbols, không dùng logo hay biểu tượng thương hiệu khác.

| Chức năng | Icon |
|---|---|
| Ảnh (tab) | `photo_library` |
| Bộ sưu tập | `collections_bookmark` |
| Tìm kiếm | `search` |
| Yêu thích | `favorite` (filled khi bật) |
| Chia sẻ | `share` |
| Xóa | `delete` |
| Thông tin | `info` |
| Thêm vào album | `library_add` |
| Chọn | `check_circle` |
| Video | `play_arrow` (badge) |

## 6. Elevation và lớp

Không dùng bóng đổ (shadow) cho ô ảnh. Lớp được phân biệt bằng màu tonal và viền 1px.

| Lớp | Thành phần | Cách thể hiện |
|---|---|---|
| 0 | lưới ảnh | `bg` |
| 1 | thẻ album, chip | `surface` / `surfaceContainer` |
| 2 | thanh nổi, thanh hành động | `chrome` 92% + `chromeStroke` + shadow rất nhẹ (elevation 3dp, chỉ ở thanh nổi) |
| 3 | sheet, dialog | `surface` + scrim nền `#000` 32% |

## 7. Motion tokens

Đặt trong `core/designsystem/Motion.kt`. Mọi giá trị là **tự đặt** cho Luma, có thể tinh chỉnh ở CP-R.

| Token | Giá trị | Dùng cho |
|---|---|---|
| `springStandard` | `spring(dampingRatio = 0.85f, stiffness = 380f)` | thả tay sau kéo, bật về |
| `springSnappy` | `spring(dampingRatio = 0.9f, stiffness = 700f)` | nút, chip, chọn ô |
| `durHero` | 320ms, `FastOutSlowIn` (dùng khi không bám tay) | mở ảnh từ lưới |
| `durHeroClose` | 280ms | đóng bằng nút back/predictive back hoàn tất |
| `durFade` | 120ms | ảnh fade in sau khi tải |
| `durCrossfadeQuality` | 150ms | thumbnail → ảnh nét |
| `durChrome` | 180ms | ẩn/hiện chrome trình xem |
| `durDensity` | 240ms | crossfade đổi mật độ lưới |
| `pressScale` | 0,96, 90ms | phản hồi nhấn ô ảnh |
| `selectInset` | 0,90 | ô ảnh đang được chọn |

**Giảm chuyển động:** khi hệ thống bật "Remove animations" (`Settings.Global.ANIMATOR_DURATION_SCALE = 0`) hoặc người dùng bật trong Cài đặt của app: hero thay bằng fade 120ms, density thay bằng chuyển ngay. Áp dụng giống nhau cho cả hai flavor. **Trong benchmark luôn giữ animation bật** (đo đúng trải nghiệm thật).

## 8. Haptic

Dùng `LocalHapticFeedback` / `View.performHapticFeedback`:

| Sự kiện | Kiểu |
|---|---|
| Đổi mức mật độ khi chụm | `SEGMENT_TICK` (API 34+), fallback `CLOCK_TICK` |
| Vào chế độ chọn bằng nhấn giữ | `LONG_PRESS` |
| Vượt ngưỡng đóng khi vuốt xuống | `GESTURE_THRESHOLD_ACTIVATE` (API 34+), fallback `CONTEXT_CLICK` |
| Kéo scrubber qua một năm | `CLOCK_TICK` |

## 9. Component

Tất cả ở `core/designsystem/components`. Mỗi component có preview light/dark trong Android Studio.

| Component | Mô tả | Trạng thái |
|---|---|---|
| `PhotoTile` | ô ảnh vuông. Nhận `MediaRef`, `sizePx` và phát `ImageRequest(purpose = GRID)` | default, pressed, loading (`surfaceContainer`), error (`broken_image`), selected (inset + tick), video (badge thời lượng), favorite (tim nhỏ góc dưới trái, chỉ ở 1 và 3 cột) |
| `SectionHeader` | tiêu đề ngày/tháng, nút "Chọn" khi đang ở chế độ chọn | normal, sticky (nền `bg` 96%) |
| `FloatingNavBar` | viên thuốc 3 mục, icon + nhãn mục đang mở | expanded, compact (khi cuộn xuống, chỉ icon) |
| `ViewModeSwitcher` | segmented "Năm · Tháng · Tất cả" dạng viên thuốc riêng, bên trái thanh nổi | 3 trạng thái |
| `TimelineScrubber` | tay nắm 4×40dp cạnh phải + nhãn bong bóng | hidden, idle (hiện khi cuộn), dragging (nhãn hiện) |
| `SelectionTopBar` | "Đã chọn 12" + Hủy + Chọn tất cả | — |
| `ActionBar` | viên thuốc nổi 4 hành động | normal, disabled (khi chọn 0) |
| `AlbumCard` | ảnh bìa vuông bo 16dp, tên (`label`) và số lượng (`caption`) dưới ảnh | normal, pressed, empty (icon) |
| `PinnedCard` | thẻ ngang 132×96dp, icon + tên, nền `surfaceContainer` | — |
| `FilterChip` | chip lọc tìm kiếm, có × khi đang áp dụng | off, on |
| `ViewerChrome` | thanh trên (back, ngày giờ, thông tin) + thanh dưới (yêu thích, chia sẻ, thêm vào album, xóa) trên gradient scrim | visible, hidden |
| `Filmstrip` | dải thumbnail 48dp | idle, scrubbing |
| `InfoSheet` | bottom sheet metadata | half, expanded |
| `EmptyState` | minh họa vector + tiêu đề + mô tả + nút | — |
| `PermissionBanner` | banner quyền giới hạn | — |

## 10. Minh họa và ảnh mẫu

- Minh họa trạng thái rỗng: vector tự vẽ, 2 màu (neutral + accent), không dùng ảnh bitmap.
- Ảnh mẫu dùng trong prototype, screenshot tài liệu và demo: **bộ dataset tự sinh** (PLAN mục 8) hoặc ảnh có giấy phép CC0 ghi rõ nguồn. Không dùng ảnh trong `docs/research/references`.

## 11. Icon app

Ý tưởng: hình tròn chồng ba "tấm ảnh" lệch nhau màu teal → xanh nhạt, nền neutral. Adaptive icon (foreground vector + background màu), hỗ trợ themed icon (monochrome layer). Thiết kế ở Phase 1, duyệt cùng mockup.
