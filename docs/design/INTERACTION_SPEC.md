# Interaction Spec: Luma Gallery

> Phiên bản 1.0, 17/12/2026. Trạng thái: **chờ duyệt (CP-R)**.
> Mọi ngưỡng và thời lượng là **giá trị tự đặt**, chỉnh được sau khi thử trên máy thật. Token motion ở [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) mục 7.
> Mỗi tương tác có mục **Ảnh hưởng tài nguyên** và **Kiểm thử**. Mọi hành vi giống hệt nhau ở Baseline và Optimized. Chỉ cách đáp ứng `ImageRequest` là khác.

## 0. Quy ước chung

- **Bám tay:** trong lúc cử chỉ đang diễn ra, thuộc tính (offset, scale, alpha) lấy trực tiếp từ vị trí ngón, không qua animation.
- **Thả tay:** dùng `springStandard`, vận tốc ban đầu là vận tốc ngón lúc thả (`VelocityTracker`).
- **Huỷ được:** mọi animation đang chạy có thể bị cử chỉ mới chặn lại và tiếp tục từ trạng thái hiện tại.
- **Phân xử cử chỉ:** ưu tiên theo thứ tự: chụm (2 ngón) > kéo dọc đóng ảnh (1 ngón, zoom = 1×, góc < 30° so với trục dọc) > vuốt ngang pager > chạm.
- **Mục đích request ảnh** (`ImageRequest.purpose`): `GRID`, `STRIP`, `COVER`, `VIEWER_PREVIEW`, `VIEWER_FULL`, `ZOOM_TILE`. **Độ ưu tiên:** `VISIBLE > VIEWER_NEIGHBOR > PREFETCH`.

---

## I1. Chụm đổi mật độ lưới

**Trạng thái:** các mức `1 → 3 → 5 → 7 → (Tháng)`. Mặc định 3.

| Pha | Hành vi |
|---|---|
| Bắt đầu | 2 ngón chạm vào lưới. Ghi `anchor` = ô gần tâm 2 ngón nhất và vị trí của nó trên màn hình |
| Đang chụm | toàn lưới scale theo `zoom` quanh tâm 2 ngón (`graphicsLayer`), giới hạn 0,6–1,6 |
| Vượt ngưỡng | chụm vào (zoom < 0,8) thì sang mức dày hơn. Chụm ra (> 1,25) thì sang mức thưa hơn. Mỗi lần chỉ đổi một mức. Haptic `SEGMENT_TICK` |
| Đổi mức | lưới mới crossfade `durDensity`. `scrollToItem(anchor)` sao cho ô neo giữ gần đúng vị trí màn hình cũ (sai số ≤ 1 hàng) |
| Từ 7 cột chụm tiếp | chuyển sang chế độ Tháng, cuộn tới tháng chứa ô neo |
| Thả tay giữa chừng | dưới ngưỡng thì lưới bật về scale 1 bằng `springSnappy` |

**Khả năng truy cập:** menu ⋮ có "Phóng to / Thu nhỏ lưới". TalkBack có custom action trên lưới.

**Ảnh hưởng tài nguyên:** đổi mức làm mọi ô trong viewport cần kích thước mới. Optimized: kích thước decode lấy theo **bucket** (ví dụ 128/256/512px theo chiều cạnh), dùng ảnh của bucket gần nhất có sẵn làm placeholder ngay lập tức. Baseline: request theo cách của baseline, placeholder là `surfaceContainer`.

**Kiểm thử:** UI test đổi 3→5→7→5→3, kiểm tra `anchor` vẫn nằm trong viewport. Benchmark **S08**.

---

## I2. Cuộn lưới và cuộn nhanh

- Fling mặc định của `LazyVerticalGrid`.
- **Tốc độ cao:** UI chung báo cho pipeline vận tốc cuộn hiện tại (`ScrollHint`). Hai flavor hiển thị cùng một placeholder; khác nhau ở chỗ pipeline có dùng `ScrollHint` hay không:
  - Optimized (thuộc O5): khi vận tốc > **6000 px/s**, hoãn decode các ô mới xuất hiện; khi chậm lại thì phát request cho viewport.
  - Baseline: bỏ qua `ScrollHint`, decode mọi ô được compose (có huỷ khi dispose).
  - Lý do để ở O5 thay vì UI: đây là kỹ thuật lập lịch request, không phải thay đổi giao diện. Người dùng chỉ thấy khác về **thời điểm** ảnh xuất hiện, đúng thứ cần đo. **Cần chốt ở CP-R.**
- Ảnh tải xong thì fade in `durFade`. Ô đã có ảnh trong cache thì hiện ngay, không fade.
- **Tiêu đề dính:** khi một section header chạm mép trên thì overlay header đổi nội dung (không animation trượt, để tránh recomposition thừa).

**Kiểm thử:** benchmark **S03** (60 giây cuộn), **S04** (cuộn xuống rồi quay lại).

---

## I3. Timeline scrubber

| Pha | Hành vi |
|---|---|
| Hiện | khi người dùng cuộn > 2 màn hình liên tiếp, tay nắm trượt vào từ mép phải 180ms |
| Ẩn | 1,5 giây sau khi ngừng cuộn và không chạm |
| Chạm tay nắm | tay nắm rộng ra 8dp, hiện bong bóng nhãn "Tháng 3 2025" bên trái |
| Kéo | vị trí Y ánh xạ tỉ lệ theo **số section (tháng)**, không theo số ảnh. Lưới nhảy bằng `scrollToItem` (không animate). Qua mốc năm mới thì haptic `CLOCK_TICK` và hiện nhãn năm trên rãnh |
| Thả | tay nắm thu lại, lưới phát request cho viewport |

**Ảnh hưởng tài nguyên:** kéo từ đầu tới cuối thư viện 5.000 ảnh trong khoảng 2 giây. Mỗi frame có viewport mới. Optimized: không phát request khi đang kéo, chỉ khi dừng ≥ 120ms; huỷ request của viewport cũ. Baseline: các ô vẫn phát request khi compose, huỷ khi dispose.

**Kiểm thử:** UI test kéo từ trên xuống dưới, lưới dừng đúng tháng. Benchmark **S15** (mới).

---

## I4. Mở ảnh: hero transition

| Pha | Hành vi |
|---|---|
| Nhấn | ô scale `pressScale` |
| Thả (tap) | ảnh của ô (đúng bitmap đang hiển thị) bay từ bounds của ô ra bounds "fit" trên màn hình, `durHero`. Đồng thời nền trình xem fade 0 → 1, chrome trình xem fade in sau 100ms |
| Nội dung trong lúc bay | **luôn là bitmap của ô** (`VIEWER_PREVIEW` = cùng key với `GRID`). Ảnh nét (`VIEWER_FULL`) được request ngay khi bắt đầu; khi xong thì crossfade `durCrossfadeQuality` (có thể sau khi animation kết thúc) |
| Ô gốc | ẩn trong lúc trình xem mở (shared element) |

**Triển khai:** `SharedTransitionLayout` bao `NavHost`. Key `"media-$id"`. Chỉ trang hiện tại của pager gắn `sharedElement`.

**Ảnh hưởng tài nguyên:** trong lúc bay có 2 bitmap: thumbnail và ảnh nét đang decode. Baseline: ảnh nét là bản decode gốc (trong guard). Optimized: ảnh nét theo kích thước màn hình.

**Kiểm thử:** UI test mở 30 ảnh liên tiếp. Benchmark **S05**, **S13** (mới: mở/đóng 30 lần, đo frame + PSS).

---

## I5. Trình xem: vuốt ngang

- `HorizontalPager`, `beyondViewportPageCount = 1`, `key = mediaId`.
- Khi trang đổi: trang mới phát `VIEWER_FULL` (ưu tiên VISIBLE). Hai trang lân cận phát `VIEWER_FULL` với ưu tiên `VIEWER_NEIGHBOR`.
- Khi ảnh đang zoom > 1×: kéo ngang thì pan ảnh trước. Chỉ khi chạm mép ảnh mới chuyển cho pager.
- Rời trang: trang cũ reset zoom về 1× (không animate).

---

## I6. Zoom và pan

| Cử chỉ | Hành vi |
|---|---|
| Chụm | scale quanh tâm 2 ngón. Min 1× (dưới 1× có lực cản tới 0,85×, thả thì bật về). Max = `max(4×, 1:1 pixel gốc)`, vượt có lực cản 15% |
| Chạm hai lần | 1× → 2,5× tại điểm chạm, animate 250ms. Từ mức > 1× → về 1× |
| Pan | khi scale > 1×. Fling có quán tính, chạm mép có overscroll lực cản |
| Chạm một lần | ẩn/hiện chrome (chờ 200ms để phân biệt với chạm hai lần) |

**Ảnh hưởng tài nguyên:** khi scale × kích thước ảnh hiển thị > độ phân giải đã decode × 1,5, phát request `ZOOM_TILE` (P2, O7) hoặc `VIEWER_FULL` ở kích thước lớn hơn có giới hạn. Baseline đã decode lớn nhất có thể từ đầu (trong guard).

**Kiểm thử:** benchmark **S06** (zoom tới cùng vùng ảnh 50MP).

---

## I7. Vuốt xuống để đóng

| Pha | Hành vi |
|---|---|
| Kích hoạt | zoom = 1×, 1 ngón kéo xuống, góc < 30° so với trục dọc, quãng > 8dp |
| Đang kéo | ảnh dịch theo ngón (cả X và Y). Scale = `1 − 0,25 × min(dy / (0,5 × H), 1)`. Alpha nền = `1 − min(dy / (0,4 × H), 1)`. Chrome ẩn ngay |
| Thả, đạt ngưỡng | `dy > 0,15 × H` **hoặc** vận tốc xuống > 1200 dp/s: ảnh bay về bounds của ô trong lưới (shared element đảo ngược) và lưới cuộn sao cho ô nằm trong viewport trước khi animate. Haptic khi vượt ngưỡng (một lần) |
| Thả, không đạt | spring về vị trí ban đầu, chrome hiện lại |
| Kéo lên | dy < 0: mở **Info sheet** (I8) thay vì đóng |

**Predictive back (Android 14+):** cử chỉ back hệ thống điều khiển cùng hàm `progress → transform` như vuốt xuống, hủy được. Hoàn tất thì chạy animation đóng.

**Ảnh hưởng tài nguyên:** sau khi đóng, ảnh `VIEWER_FULL` của trang hiện tại và các trang lân cận phải được giải phóng khỏi tham chiếu UI. Optimized còn trả về pool / evict theo chính sách O6.

**Kiểm thử:** benchmark **S14** (mới: mở → vuốt đóng 50 lần, đo PSS theo thời gian và frame).

---

## I8. Bảng thông tin (Info sheet)

- Mở bằng vuốt lên trong trình xem hoặc nút `info`.
- `ModalBottomSheet` 2 mức: nửa màn hình (ảnh thu lên phía trên, scale fit vùng còn lại) và mở rộng.
- Nội dung: ngày giờ, tên file, kích thước file, độ phân giải, megapixel, MIME, thư mục, camera và thông số (nếu có EXIF), vị trí (nếu có quyền `ACCESS_MEDIA_LOCATION` và có dữ liệu; chỉ hiện tọa độ dạng chữ, không bản đồ vì không có INTERNET).
- Đọc EXIF bằng `ExifInterface` trên `Dispatchers.IO` khi sheet mở, không đọc trước.

---

## I9. Dải thumbnail (filmstrip)

- Hiện cùng chrome trình xem, nằm trên thanh hành động.
- `LazyRow`, ô 36×48dp bo 6dp, ô hiện tại 56×48dp, cách nhau 2dp, căn giữa ô hiện tại.
- **Kéo dải:** pager nhảy theo ô ở tâm (`scrollToPage`, không animate). Ảnh lớn chỉ hiện `VIEWER_PREVIEW` trong lúc kéo.
- **Dừng ≥ 120ms:** phát `VIEWER_FULL` cho ảnh ở tâm.
- **Vuốt pager:** dải animate để ô hiện tại về tâm.
- Request của dải: `purpose = STRIP`, kích thước = bucket nhỏ nhất (giống lưới 7 cột).

**Kiểm thử:** benchmark **S18** (mới: kéo dải qua 50 ảnh, đo frame, PSS, số decode).

---

## I10. Chọn nhiều

| Thao tác | Hành vi |
|---|---|
| Vào chế độ chọn | nhấn giữ 400ms một ô (haptic `LONG_PRESS`, ô đó được chọn) **hoặc** nút "Chọn" ở thanh trên |
| Kéo sau nhấn giữ | không nhấc ngón, kéo qua các ô: mọi ô giữa ô bắt đầu và ô hiện tại (theo thứ tự lưới) được chọn. Kéo ngược thì bỏ chọn phần vượt |
| Tự cuộn | ngón trong vùng 64dp sát mép trên/dưới của lưới: cuộn với tốc độ tỉ lệ độ sâu vào vùng, tối đa 1600 dp/s |
| Chạm khi đang chọn | bật/tắt chọn ô |
| Kéo trên vùng không phải ô | cuộn lưới bình thường |
| Tiêu đề ngày | nút "Chọn tất cả" / "Bỏ chọn" của ngày đó |
| Thanh trên | "Đã chọn N", Hủy, Chọn tất cả |
| Thanh dưới | `ActionBar` thay `FloatingNavBar`: Chia sẻ, Thêm vào album, Yêu thích, Xóa |
| Thoát | Hủy, back, hoặc bỏ chọn hết |
| Hiển thị ô chọn | inset `selectInset` + vòng tick accent góc trên phải, `springSnappy` |

**Trạng thái:** `Set<Long>` trong ViewModel, cập nhật theo lô mỗi frame khi kéo. Lưu qua xoay màn hình bằng `LongArray`.

**Ảnh hưởng tài nguyên:** tự cuộn + cập nhật nhiều ô mỗi frame. Đây là chi phí UI chung, không khác giữa flavor, nhưng tự cuộn tạo request ảnh như cuộn thường.

**Kiểm thử:** UI test chọn dãy 3/5/7 cột, kiểm tra đúng tập ID. Benchmark **S16** (mới: kéo chọn 300 ảnh có tự cuộn).

---

## I11. Xóa, khôi phục, yêu thích, chia sẻ

- **Xóa:** `MediaStore.createTrashRequest` (API 30+) → hộp thoại hệ thống → ảnh biến mất khỏi lưới với `animateItem()` (fade + co). Snackbar "Đã chuyển 3 ảnh vào thùng rác · Hoàn tác" (hoàn tác = `createTrashRequest(…, false)`, lại có hộp thoại hệ thống).
- **Gần đây đã xóa:** album ghim, hiển thị ảnh `IS_TRASHED`, có Khôi phục / Xóa vĩnh viễn (`createDeleteRequest`).
- **Yêu thích:** `MediaStore.createFavoriteRequest` → tim chuyển filled với scale 1 → 1,2 → 1 (`springSnappy`). Thay đổi phản ánh ngay ở UI (optimistic), hoàn tác nếu người dùng từ chối hộp thoại.
- **Chia sẻ:** `Intent.ACTION_SEND` / `ACTION_SEND_MULTIPLE` + `FLAG_GRANT_READ_URI_PERMISSION`, qua Android Sharesheet.

---

## I12. Chuyển tab và chế độ xem

- Chuyển tab: crossfade 150ms, giữ vị trí cuộn của từng tab (`rememberSaveable` state của grid).
- Chạm lại tab Ảnh khi đang ở tab Ảnh: cuộn về ảnh mới nhất (animate nếu < 3 màn hình, nhảy nếu xa hơn).
- **Năm · Tháng · Tất cả:** crossfade `durDensity`. Chạm một thẻ Năm → chế độ Tháng tại năm đó. Chạm một thẻ Tháng → Tất cả, cuộn tới tháng đó.
- Thanh nổi: cuộn xuống > 48dp thì thu gọn (chỉ icon, `ViewModeSwitcher` ẩn). Cuộn lên thì mở lại.

---

## I13. Trạng thái tải

| Tình huống | Hành vi |
|---|---|
| Ô chưa có ảnh | nền `surfaceContainer` tĩnh, không shimmer |
| Ảnh xong | fade `durFade` (bỏ qua nếu có sẵn trong cache bộ nhớ) |
| Lỗi decode | icon `broken_image` 24dp giữa ô, chạm để thử lại |
| Khởi động | khung app + lưới placeholder hiện ngay; trang metadata đầu tiên vào trong < 1 frame sau khi query xong |
| Thư viện rỗng | `EmptyState` |
| Quyền bị từ chối | `EmptyState` + nút "Cấp quyền" / "Mở Cài đặt" |
| Quyền giới hạn | `PermissionBanner` đầu lưới |
| Media thay đổi (ảnh mới chụp) | ảnh chèn vào đầu với `animateItem()`, không nhảy vị trí cuộn nếu người dùng không ở đầu |

---

## Phụ lục: ánh xạ tương tác → benchmark

| Tương tác | Kịch bản | Trạng thái kịch bản |
|---|---|---|
| I1 Chụm đổi mật độ | S08 | có trong PLAN, cập nhật |
| I2 Cuộn | S03, S04 | có |
| I3 Scrubber | **S15** | mới |
| I4 Hero mở/đóng | S05, **S13** | S13 mới |
| I5 Vuốt ngang trong viewer | **S17** | mới |
| I6 Zoom | S06 | có |
| I7 Vuốt đóng | **S14** | mới |
| I9 Filmstrip | **S18** | mới |
| I10 Kéo chọn | **S16** | mới |
| I12 Năm/Tháng | **S19** | mới |
| I13 Khởi động | S01, S02 | có |
