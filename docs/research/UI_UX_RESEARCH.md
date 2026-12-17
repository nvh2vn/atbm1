# Nghiên cứu UI/UX các ứng dụng thư viện ảnh

> Luma Gallery, đồ án Tối ưu phần mềm di động. Phiên bản 1.0, 17/12/2026.
> Trạng thái: **chờ chủ dự án duyệt (CP-R)**. Chưa triển khai UI chính thức.

## 0. Phạm vi, phương pháp và mức độ tin cậy

### 0.1. Ứng dụng khảo sát

| Ứng dụng | Nền tảng | Phiên bản hiện hành tại thời điểm khảo sát | Lý do chọn |
|---|---|---|---|
| Apple Photos | iOS | iOS 27 (iOS 27.2, 11/2026). Thiết kế dựa trên iOS 26 (Liquid Glass, quay lại thanh tab) | Chuẩn mực về cử chỉ và chuyển cảnh |
| Google Photos | Android, iOS | 7.9x (Collections mới 10/2026, thanh điều hướng nổi trên Android 7/2026) | Gallery phổ biến nhất trên Android, timeline và scrubber tốt |
| Samsung Gallery | Android (One UI) | One UI 8.5 / 9 (Android 16–17) | Gallery OEM lớn nhất, nhiều cử chỉ riêng |
| Aves Gallery | Android (Flutter) | nhánh `develop`, 12/2026 | Mã nguồn mở BSD-3, pipeline thumbnail/tile đọc được |
| Fossify Gallery | Android (View/Kotlin) | nhánh `main`, 12/2026 | Mã nguồn mở GPL-3, kiến trúc truyền thống, thư viện được dùng nhiều |
| Immich (mobile) | Android, iOS | 2.x | Timeline mới với scrubber theo mốc thời gian, xử lý thư viện rất lớn |

### 0.2. Phương pháp

1. Đọc tài liệu chính thức và bài viết về phiên bản hiện hành (danh sách ở mục 12).
2. Đọc mã nguồn mở (Aves, Fossify) để hiểu cơ chế bên dưới, đặc biệt là pipeline ảnh.
3. Phân tích ảnh chụp màn hình được phép lưu (xem `references/SOURCES.md`).
4. Đối chiếu với các mẫu tương tác đã ổn định trong nhiều năm của từng app.

### 0.3. Mức độ tin cậy

Mỗi nhận định trong tài liệu được gắn nhãn:

- **[N]** có nguồn bài viết hoặc tài liệu chính thức (link ở mục 12).
- **[M]** đọc trực tiếp từ mã nguồn mở.
- **[Q]** quan sát hành vi đã ổn định qua nhiều phiên bản, **cần xác minh lại trên máy thật** ở bước kiểm tra thiết kế. Thông số chính xác (thời lượng animation, ngưỡng vuốt) của app thương mại không được công bố. Mọi con số Luma dùng là **giá trị tự đặt** trong INTERACTION_SPEC, không phải số "đo được" từ app khác.

Không có quyền truy cập trực tiếp thiết bị iPhone hoặc Samsung trong phiên nghiên cứu này. Chủ dự án nên tự quay video thao tác trên máy thật (nếu có) để đối chiếu nhãn [Q] trước CP-R.

---

## 1. Tổng quan từng ứng dụng

### 1.1. Apple Photos (iOS 26–27)

- **Điều hướng [N]:** iOS 18 bỏ thanh tab, gộp mọi thứ vào một màn cuộn duy nhất. Người dùng phản đối nhiều, nên iOS 26 đưa thanh tab trở lại với 3 mục **Library, Collections, Search**. Nút Search tách riêng ở đáy. iOS 27 không đổi thiết kế lớn, chủ yếu thêm tính năng AI chỉnh sửa, xếp hạng sao và từ khóa.
- **Library [N]:** lưới ảnh quen thuộc. Khi cuộn, các nút Library/Collections "biến hình" thành bộ chọn **Năm / Tháng / Tất cả**.
- **Collections [N]:** các mục (album, người, chuyến đi, tiện ích…) có thể sắp xếp lại, thu gọn hoặc mở rộng. Có 3 kiểu hiển thị kích thước thẻ (đồng đều nhỏ, đồng đều lớn, mặc định có thẻ nổi bật).
- **Ngôn ngữ thị giác [N]:** Liquid Glass. Các nút và thanh điều hướng là lớp kính mờ, khúc xạ nội dung phía sau. Nội dung ảnh luôn là trọng tâm.
- **Cử chỉ [Q]:** chụm hai ngón đổi mật độ lưới, có thể chuyển giữa ô vuông và ô giữ tỉ lệ. Chạm ảnh thì ảnh phóng ra từ đúng vị trí ô. Vuốt xuống để đóng, ảnh đi theo tay. Vuốt lên mở thông tin. Dải thumbnail ở đáy trình xem để tua nhanh. Chọn nhiều bằng nút "Select" rồi kéo ngón qua các ô.

**Điều đáng học:** độ liên tục không gian (spatial continuity). Ảnh luôn "là một vật thể" di chuyển giữa lưới và trình xem, không bao giờ bị thay bằng màn hình mới. Cử chỉ nào cũng có thể huỷ giữa chừng (interruptible).

**Điều không nên chép:** Liquid Glass phụ thuộc compositor của iOS. Làm tương tự trên Android bằng blur thời gian thực rất tốn GPU (xem mục 10). Bố cục và icon SF Symbols thuộc Apple.

### 1.2. Google Photos (7.9x)

- **Điều hướng [N]:** Photos, Collections, (Create), Search. Trên iOS có thanh công cụ dạng viên thuốc nổi từ 2/2026. Android chuyển sang **thanh điều hướng nổi** từ 7/2026 (bản 7.82). Đây là mẫu chạy trước tài liệu Material 3 Expressive chính thức.
- **Collections [N] (10/2026):** mục "Ghim" đầu trang (mặc định Yêu thích, Ảnh chụp màn hình, Thùng rác). Tiếp theo là các băng chuyền: Trên thiết bị, Album, Người & thú cưng, Địa điểm, Tài liệu. Cuối trang là lưới "Bộ sưu tập khác". Mỗi mục ẩn hoặc sắp xếp lại được.
- **Timeline [Q]:** chụm đổi qua nhiều mức (tháng, ngày, lưới thoải mái). Có thanh kéo nhanh (scrubber) ở cạnh phải, hiện nhãn năm và tháng khi kéo. Ảnh trong lưới giữ tỉ lệ ở mức thoải mái, cắt vuông ở mức dày.
- **Chọn nhiều [Q]:** nhấn giữ một ảnh để vào chế độ chọn, giữ nguyên ngón và kéo để chọn liền một dãy. Kéo tới mép màn hình thì lưới tự cuộn. Có ô chọn ở tiêu đề ngày để chọn cả ngày.
- **Trình xem [Q]:** vuốt xuống để đóng, vuốt lên mở bảng thông tin, thanh hành động ở đáy.

**Điều đáng học:** scrubber cho thư viện lớn, kéo để chọn liên tục, Collections có thể tùy biến.

**Điều không nên chép:** Create, Ask Photos, tính năng cloud, AI. Ngoài phạm vi, và đều cần mạng.

### 1.3. Samsung Gallery (One UI 8.5 – 9)

- **One UI 8.5 [N]:** tìm kiếm cho kết quả ngay khi gõ, tìm được đoạn trong video. Photo Assist, Remaster dùng AI tạo sinh. Có album riêng tư.
- **One UI 9 [N]:** bỏ viền trắng quanh ảnh trong tab Pictures (lưới sạch hơn). Bản rò rỉ mô tả khay xem nhanh các ảnh đã chọn, nền mờ. Thanh dưới nổi, gọn hơn.
- **Cấu trúc [Q]:** Pictures, Albums, Stories, Menu. Chụm đổi qua các mức tới chế độ Năm. Có thanh kéo nhanh theo ngày.

**Điều đáng học:** **khay xem nhanh ảnh đã chọn** (giảm lo lắng "mình đã chọn những gì?"). Lưới không viền, khoảng cách 1–2px.

**Điều không nên chép:** Stories, AI edit. Viền, bóng và nhiều lớp trang trí ở các bản One UI cũ.

### 1.4. Aves Gallery

- **Bố cục [M]:** lưới **mosaic** giữ tỉ lệ ảnh, nhóm theo tháng với tiêu đề in hoa. **Chip bộ lọc** (Yêu thích, tag, quốc gia) có thể gỡ ngay bằng nút ×. Thanh dưới 4 mục (Collection, Video, Favorite, Album).
- **Trình xem [M]:** overlay trên cùng cho vị trí, ngày giờ, độ phân giải, địa điểm. Các nút tròn nổi ở dưới (yêu thích, chia sẻ, xóa, thêm).
- **Pipeline thumbnail [M], ở `ThumbnailFetcher.kt`:**
  1. Khi không yêu cầu kích thước cụ thể, lấy **thumbnail chất lượng thấp từ ContentResolver/MediaStore** (Android 10+: `loadThumbnail`), nhanh và rẻ.
  2. Nếu không có hoặc cần chất lượng cao hơn, dùng Glide decode **đúng kích thước yêu cầu** (theo dp × mật độ màn hình).
  3. Nếu bitmap trả về lớn hơn yêu cầu đáng kể, scale xuống.
  4. Có **ngưỡng "danger"**: từ chối thumbnail có `byteCount` quá lớn thay vì để app OOM.
- **Ảnh lớn [M]:** `RegionFetcher.kt` decode theo vùng (tile) khi phóng to.

**Điều đáng học:** pipeline 2 tầng (rẻ trước, nét sau), ngưỡng an toàn theo byte, tile decoding. Đây chính là các kỹ thuật O1, O6, O7 trong PLAN. Bộ lọc chip rõ ràng.

**Điều không nên chép:** mật độ thông tin cao (nhiều metadata, bản đồ, thống kê) phù hợp người dùng chuyên sâu, không hợp mục tiêu "tối giản, ảnh là trọng tâm".

### 1.5. Fossify Gallery

- **Thư viện [M]:** Glide 5 (decode, cache), `subsampling-scale-image-view` (ảnh lớn theo tile), `gestureviews` (zoom, pan), Media3 ExoPlayer (video).
- **Bố cục [M]:** màn hình chính theo **thư mục**, lưới 2 cột ảnh bìa tràn, tên và số lượng chồng lên ảnh. Thanh tìm kiếm dạng viên thuốc ở trên.
- **Trình xem [M]:** thanh trên/dưới phủ **gradient scrim** (không blur), nên rẻ và luôn đọc được chữ.

**Điều đáng học:** gradient scrim thay cho blur, bìa album tràn viền. Dùng được làm mốc tham chiếu "app gallery Android truyền thống".

**Điều không nên chép:** điều hướng theo thư mục làm màn chính (trái với timeline), giao diện View cũ.

### 1.6. Immich (mobile)

- **Timeline [N]:** viết lại timeline (bản 1.136, 7/2025) để xử lý thư viện rất lớn. Scrubber có nhãn mốc thời gian và chỉ báo vị trí khi cuộn.
- **Bài học từ lỗi [N]:** có báo cáo về ô trống (placeholder) hiện lâu trên iOS khi cuộn nhanh, và timeline không cập nhật ở một phiên bản. **Scrubber và cuộn nhanh là nơi dễ lộ vấn đề hiệu năng nhất.**

---

## 2. Visual design: layout, typography, spacing, icon

| Khía cạnh | Apple | Google | Samsung | Aves | Fossify | Kết luận cho Luma |
|---|---|---|---|---|---|---|
| Khoảng cách giữa ô | rất nhỏ (~1–2pt) [Q] | nhỏ, ô bo góc nhẹ ở mức thoải mái [Q] | 1–2px, bỏ viền ở One UI 9 [N] | ~2dp [M] | 1px [M] | **1dp** ở mật độ dày, **2dp** ở 3 cột. Không bo góc ô trong lưới, bo góc ở thẻ album |
| Tiêu đề | chữ đậm lớn, nằm trên lớp kính | Google Sans, tiêu đề ngày vừa phải | tiêu đề lớn thu gọn khi cuộn | chữ in hoa nhỏ | Material cơ bản | **Tiêu đề lớn thu gọn khi cuộn** (large → small top bar). Ngày tháng dùng chữ thường, đậm vừa |
| Màu nền | trắng/đen thuần | trắng/đen, surface tonal | trắng/đen | xám đậm | theo theme | **Nền neutral gần trắng/gần đen**, accent một màu (DESIGN_SYSTEM) |
| Icon | SF Symbols | Material Symbols | One UI icons | Material | Material | **Material Symbols Rounded, nét 300–400** (Apache-2.0) |
| Chrome (thanh trên/dưới) | Liquid Glass | thanh nổi viên thuốc, nền tonal | thanh nổi | thanh nổi bo tròn | gradient scrim | **Thanh nổi viên thuốc, nền tonal đặc 92% + viền mảnh**, không blur thời gian thực |

**Vì sao trải nghiệm tốt:** cả 5 app đều giảm tối đa "trang trí" trên lưới. Ảnh chiếm >90% diện tích, chrome thu nhỏ hoặc trong suốt. Mắt người đọc thời gian qua tiêu đề ngày và qua chính nội dung ảnh, không cần khung.

---

## 3. Navigation và information architecture

| App | Cấp 1 | Nơi đặt Album | Search | Settings |
|---|---|---|---|---|
| Apple | Library · Collections · Search [N] | Collections | tab riêng, nút ở đáy | trong menu, ngoài app |
| Google | Photos · Collections · Search (+Create) [N] | Collections | tab | avatar |
| Samsung | Pictures · Albums · Stories · Menu [Q] | tab Albums | icon trên cùng | Menu |
| Aves | Collection · Video · Favorite · Album [M] | tab | icon trên | drawer |
| Fossify | Thư mục là màn chính [M] | màn chính | ô search trên | menu ⋮ |

**Nhận xét:** hai app lớn nhất đều hội tụ về mô hình **Thư viện (timeline) / Bộ sưu tập / Tìm kiếm**. Apple thử bỏ tab (iOS 18) rồi phải quay lại (iOS 26). Bài học: **giữ cấu trúc phẳng, dễ đoán, tối đa 3–4 mục**.

**Đề xuất cho Luma:** 3 mục **Ảnh · Bộ sưu tập · Tìm kiếm**, thanh điều hướng nổi. Cài đặt nằm trong menu ⋮ trên thanh tiêu đề của tab Ảnh.

---

## 4. Lưới ảnh và timeline

### 4.1. Cơ chế

| Cơ chế | Cách hoạt động | Ưu | Nhược |
|---|---|---|---|
| Ô vuông (center-crop) | mọi ô cùng kích thước, ảnh cắt giữa | đều, dễ tính layout, dễ đoán vị trí khi chụm | mất phần ảnh dọc/ngang |
| Mosaic giữ tỉ lệ (Aves, Google mức thoải mái) | hàng có chiều cao cố định, chiều rộng theo tỉ lệ | đẹp, thấy toàn ảnh | layout phải tính trước theo metadata, ô kích thước lẻ dẫn tới nhiều bucket kích thước decode |
| Nhóm theo ngày/tháng | tiêu đề chèn giữa lưới | định hướng thời gian | tiêu đề làm vị trí ô không còn là `index % cột` |
| Mức Năm/Tháng | mỗi nhóm một ảnh đại diện lớn | lướt nhanh hàng năm ảnh | ảnh đại diện lớn tốn RAM, phải chọn ảnh đại diện |
| Chụm đổi mật độ | số cột đổi theo cử chỉ, có animation | trực quan | tải lại toàn bộ ảnh đang hiển thị ở kích thước mới |
| Scrubber cạnh phải | kéo để nhảy theo mốc thời gian | bắt buộc với thư viện >5k ảnh | kéo nhanh lướt qua hàng nghìn ô, dễ "bão request" |

### 4.2. Đề xuất cho Luma

- Mức mặc định **3 cột vuông** (giống mặc định phổ biến). Chụm qua lại các mức **1 · 3 · 5 · 7 cột** trong chế độ "Tất cả", có animation và **giữ ảnh dưới tâm hai ngón làm điểm neo**.
- Bộ chọn **Năm · Tháng · Tất cả** (segmented) nằm trong thanh nổi ở đáy, hiện khi ở tab Ảnh. Từ mức 7 cột chụm tiếp thì chuyển sang Tháng.
- Mosaic giữ tỉ lệ để **P2**, vì nó tạo nhiều kích thước decode, làm phức tạp phần so sánh.
- Scrubber cạnh phải xuất hiện khi cuộn, ẩn sau 1,5 giây. Kéo thì hiện nhãn "Tháng 3 2025".

### 4.3. Triển khai Compose

- `LazyVerticalGrid(GridCells.Fixed(n))`, tiêu đề dùng `span = { GridItemSpan(maxLineSpan) }`. `key = mediaId` ổn định, `contentType` tách header và ô ảnh để tái sử dụng slot.
- `LazyVerticalGrid` **không có `stickyHeader`** (chỉ `LazyColumn` có). Tiêu đề dính được vẽ bằng một overlay đọc `firstVisibleItemIndex` và tra bảng section. Bảng này tính sẵn ở ViewModel, không tính trong composition.
- Chụm: `pointerInput` + `awaitEachGesture` đọc `calculateZoom()`. Khi vượt ngưỡng thì đổi `n` và gọi `gridState.scrollToItem(anchorIndex, anchorOffset)` để giữ điểm neo. Hiệu ứng chuyển mức dùng `graphicsLayer { scaleX/scaleY }` trên toàn lưới trong lúc chụm, rồi crossfade sang lưới mới (cách nhiều app dùng, rẻ hơn animate từng ô).
- `Modifier.animateItem()` chỉ dùng khi chèn/xóa ảnh, không dùng cho cả lưới lúc đổi cột (quá tốn với hàng trăm ô).

---

## 5. Cử chỉ, animation, transition, micro-interaction

| Tương tác | Apple [Q] | Google [Q] | Samsung [Q] | Aves/Fossify [M/Q] | Luma |
|---|---|---|---|---|---|
| Mở ảnh từ lưới | ảnh phóng ra từ ô (hero) | hero | hero | hero (Aves), fade (Fossify) | **Hero bằng `SharedTransitionLayout`** |
| Đóng ảnh | vuốt xuống, ảnh thu về ô | vuốt xuống | vuốt xuống | vuốt xuống | **Vuốt xuống + predictive back**, cả hai đều thu về đúng ô |
| Huỷ giữa chừng | có | có | có | một phần | **Bắt buộc**: thả tay dưới ngưỡng thì ảnh bật về |
| Chạm hai lần | zoom tại điểm chạm | zoom tại điểm chạm | zoom | zoom | zoom 2,5× tại điểm chạm, chạm lại về 1× |
| Haptic | chạm nhẹ khi đổi mật độ, khi bắt đầu chọn | khi nhấn giữ | có | ít | **Haptic nhẹ** khi: đổi mức chụm, vào chế độ chọn, qua ngưỡng đóng ảnh |
| Phản hồi nhấn | ô mờ nhẹ | ripple | ô thu nhỏ nhẹ | ripple | **Ô thu nhỏ 0,96× trong 90ms**, không ripple (ripple trên ảnh trông bẩn) |

**Vì sao trải nghiệm tốt:** (1) chuyển động bám tay theo vị trí ngón, không chạy theo thời gian cố định. (2) vật thể không biến mất mà di chuyển. (3) mọi chuyển động đều huỷ được. (4) thời lượng ngắn (khoảng 200–350ms) và dùng đường cong có quán tính.

**Triển khai Compose:** `SharedTransitionLayout` + `Modifier.sharedElement()` / `sharedBounds()` với `AnimatedContent` hoặc Navigation Compose. `PredictiveBackHandler` để đồng bộ cử chỉ back hệ thống (Android 14+, mặc định bật khi targetSdk 36). `Animatable` + `spring()` cho phần bám tay.

---

## 6. Trình xem ảnh: zoom, pan, vuốt, đóng

### 6.1. Cơ chế chuẩn (cả 5 app)

1. **Vuốt ngang** chuyển ảnh. Khi đang phóng to, pan tới mép ảnh rồi mới chuyển trang.
2. **Chụm** zoom quanh tâm hai ngón. Vượt giới hạn có lực cản và bật lại.
3. **Chạm hai lần** zoom vào điểm chạm.
4. **Vuốt xuống ở mức 1×** để đóng. Nền mờ dần theo khoảng cách kéo.
5. **Vuốt lên** mở bảng thông tin (Apple, Google). Aves hiện thông tin ở overlay.
6. **Chạm một lần** ẩn/hiện chrome, nền đổi sang đen (chế độ "tập trung").

### 6.2. Tải ảnh trong trình xem

- Hiện ngay **thumbnail đang có trong cache của lưới** (cùng ảnh, độ phân giải thấp), rồi crossfade sang ảnh vừa màn hình. Nhờ vậy hero transition không bao giờ thấy ô trống. Aves có cơ chế 2 tầng tương tự [M].
- Khi zoom vượt độ phân giải ảnh vừa màn hình: tải ảnh lớn hơn hoặc decode theo tile (Aves `RegionFetcher` [M], Fossify `subsampling-scale-image-view` [M]).

### 6.3. Đề xuất Luma

- `HorizontalPager` với `beyondViewportPageCount = 1` (chỉ 1 trang mỗi bên).
- Zoom: viết `Modifier.zoomable` riêng (dễ giải thích trong báo cáo), hoặc dùng module `zoomable` của thư viện Telephoto (Apache-2.0, **chỉ phần xử lý cử chỉ, không dùng phần tải ảnh** để không thay pipeline nghiên cứu). Chốt ở CP-R.
- Giới hạn zoom: tối đa bằng **max(4×, tỉ lệ 1:1 pixel gốc)**.
- Vuốt xuống chỉ kích hoạt khi zoom = 1× và hướng kéo chủ yếu theo chiều dọc.

---

## 7. Dải thumbnail trong trình xem (filmstrip)

- **Apple [Q]:** dải nhỏ ở đáy, ảnh hiện tại rộng hơn các ảnh khác, kéo dải thì ảnh lớn đổi theo ngay.
- **Aves [M]:** overlay dải thumbnail tùy chọn trong trình xem.
- **Google, Samsung [Q]:** không có dải cố định, hoặc chỉ có khi chỉnh sửa.

**Ưu:** tua nhanh trong cụm ảnh chụp liên tiếp. **Nhược:** thêm một luồng request ảnh song song với pager. Nếu kéo nhanh thì vừa decode thumbnail dải vừa decode ảnh lớn.

**Đề xuất Luma (P1):** `LazyRow` có snap, ô 36×48dp, ô hiện tại 56×48dp. **Dùng chung kích thước decode với mức 7 cột của lưới** để trúng cache. Khi kéo dải, ảnh lớn **chỉ hiện thumbnail**. Chỉ khi dải dừng ≥120ms mới yêu cầu ảnh vừa màn hình. Đồng bộ hai chiều với pager.

---

## 8. Chọn nhiều

| App | Vào chế độ chọn | Chọn dãy | Hiển thị | Thoát |
|---|---|---|---|---|
| Apple [Q] | nút "Select" | kéo ngón qua các ô | dấu tick, đếm ở tiêu đề | "Cancel" |
| Google [Q] | nhấn giữ | nhấn giữ rồi kéo, tự cuộn ở mép | vòng tick, ô thu nhỏ | × |
| Samsung [N/Q] | nhấn giữ | kéo | khay xem nhanh ảnh đã chọn (One UI 9, bản rò rỉ) | back |
| Fossify [Q] | nhấn giữ | kéo | tick | back |

**Đề xuất Luma:**
- Nhấn giữ hoặc nút "Chọn" để vào chế độ chọn. **Nhấn giữ rồi kéo** để chọn dãy liên tục. Kéo ngược lại thì bỏ chọn các ô vừa đi qua. **Tự cuộn** khi ngón ở trong vùng 64dp sát mép trên/dưới.
- Ô được chọn thu nhỏ 0,9× (inset) và có vòng tick accent. Tiêu đề ngày có nút "Chọn tất cả".
- Thanh hành động nổi ở đáy: Chia sẻ · Thêm vào album · Yêu thích · Xóa. Bộ đếm ở thanh trên.
- **Khay xem nhanh (P2):** chạm bộ đếm thì mở bottom sheet lưới nhỏ các ảnh đã chọn.
- Trạng thái chọn lưu dạng `Set<MediaId>` (Long), **không giữ object hay bitmap**. Lưu qua xoay màn hình bằng `rememberSaveable` + saver dạng `LongArray`.

---

## 9. Quản lý album

- **Apple [N]:** Collections tùy biến, thu gọn và sắp xếp mục.
- **Google [N]:** mục Ghim, các băng chuyền, "Bộ sưu tập khác", nút Reorder.
- **Samsung, Fossify [Q/M]:** lưới album 2–3 cột, bìa tràn viền.

**Đề xuất Luma:** màn Bộ sưu tập gồm:
1. **Ghim:** Yêu thích, Video, Ảnh chụp màn hình, Gần đây đã xóa. Hàng thẻ ngang.
2. **Album của tôi:** album ảo do người dùng tạo (Room). Lưới 2 cột, thẻ bo 16dp, tên và số lượng **nằm dưới ảnh** (không chồng lên ảnh, để đọc được cả khi ảnh sáng).
3. **Trên thiết bị:** thư mục bucket (Camera, Download, Screenshots, Zalo…). Lưới 2 cột.
4. Thao tác: tạo album (chọn ảnh từ picker trong app), đổi tên, xóa (không xóa ảnh), thêm ảnh từ trình xem hoặc chế độ chọn.
5. Sắp xếp lại và ẩn mục: **P2**.

---

## 10. Trạng thái tải và trải nghiệm với hàng nghìn ảnh

| Vấn đề | Cách các app xử lý | Đề xuất Luma |
|---|---|---|
| Ô chưa có ảnh | nền màu trung tính, ảnh fade in khi xong [Q] | Nền `surfaceContainer`, fade 120ms. **Không shimmer** (shimmer chạy animation liên tục, tốn CPU và pin, và làm nhiễu số đo frame) |
| Mở app lần đầu | Apple/Google hiện ngay lưới nhờ đã có index sẵn [Q] | Hiện khung lưới ngay, trang metadata đầu (khoảng 200 dòng gần nhất) và cuộn về cuối. `reportFullyDrawn()` khi hàng ô đầu tiên đã có ảnh |
| Cuộn nhanh, kéo scrubber | Immich có lỗi ô trống lâu [N]. App tốt bỏ qua việc decode khi đang kéo | Khi tốc độ cuộn vượt ngưỡng hoặc đang kéo scrubber: **chỉ hiện placeholder, không phát request**. Khi chậm lại thì phát request cho viewport |
| Quyền giới hạn (Android 14+) | banner "Chỉ có một số ảnh" + nút quản lý | Banner cố định đầu tab Ảnh với nút "Chọn thêm ảnh" |
| Thư viện rỗng | minh họa + hướng dẫn | Minh họa vector, 1 câu, nút mở Camera |
| Lỗi đọc ảnh | icon ảnh hỏng | Icon `broken_image` + chạm để thử lại |

---

## 11. Bảng tổng hợp: chi phí bộ nhớ và tài nguyên của từng cơ chế tương tác

Đây là cầu nối giữa thiết kế UI và phần nghiên cứu tối ưu. Mỗi dòng là một điểm mà Baseline và Optimized sẽ khác nhau **về cách xử lý bên trong**, không khác nhau về giao diện.

| Cơ chế UI | Rủi ro bộ nhớ / tài nguyên | Baseline (ngây thơ hợp lý) | Optimized | Kỹ thuật PLAN | Kịch bản đo |
|---|---|---|---|---|---|
| Lưới 3–7 cột | decode ảnh gốc cho ô nhỏ: 12MP ≈ 45,8 MiB/ảnh | decode full rồi scale khi vẽ | decode đúng kích thước ô, bucket theo mức cột | O1 | S03 |
| Chụm đổi mật độ | tải lại toàn bộ viewport ở kích thước mới, peak khi 2 lưới cùng tồn tại | request lại tất cả | dùng ảnh bucket gần nhất làm placeholder, bucket chia sẻ giữa các mức | O1, O2 | S08 |
| Tiêu đề dính, nhóm ngày | tính lại nhóm mỗi lần đổi dữ liệu | tính trên toàn danh sách | tính theo trang, tăng dần | O4 | S01, S11 |
| Scrubber | lướt qua hàng nghìn ô trong vài giây, bão request | request mọi ô đi qua, có huỷ khi dispose | bỏ request khi tốc độ cao, ưu tiên viewport khi dừng | O5 | S15 |
| Hero transition | giữ 2 bản bitmap (ô + trình xem) trong lúc chuyển | decode ảnh lớn rồi mới chạy animation | dùng thumbnail trong cache làm khung đầu, ảnh lớn tải song song | O2, O6 | S13 |
| Vuốt xuống đóng | ảnh lớn còn bị giữ sau khi đóng | giải phóng khi màn bị hủy | giải phóng ảnh lớn ngay khi đóng, giữ thumbnail | O6 | S14 |
| Pager trình xem | decode ảnh lân cận | 1 trang mỗi bên, kích thước gốc (có guard) | 1 trang mỗi bên, kích thước màn hình | O1, O6 | S05 |
| Zoom ảnh lớn | ảnh 50MP ≈ 190 MiB nếu decode nguyên | decode lớn nhất trong guard an toàn | ảnh vừa màn hình + tile khi zoom (P2) | O1, O7 | S06 |
| Dải thumbnail | luồng request thứ hai song song với pager | request riêng, không dùng chung cache | dùng chung bucket với lưới 7 cột, trì hoãn ảnh lớn khi đang kéo | O2, O5 | S18 |
| Kéo để chọn dãy | tự cuộn cộng với cập nhật trạng thái nhiều ô mỗi frame | `Set` immutable tạo lại mỗi lần | cập nhật theo lô mỗi frame, chỉ recompose ô đổi trạng thái | (UI, ngoài O) | S16 |
| Năm / Tháng | ảnh đại diện lớn | decode gốc | decode theo kích thước thẻ | O1 | S19 |
| Bìa album | nhiều ảnh bìa cỡ vừa | decode gốc | bucket thẻ, cache | O1, O2 | S08 |
| Video trong lưới | trích thumbnail video tốn CPU | lấy frame bằng `MediaMetadataRetriever` mỗi lần | thumbnail hệ thống / cache, đúng kích thước | O1, O3 | S10 |
| Blur chrome | `RenderEffect` blur chạy mỗi frame trên GPU | **không dùng ở cả hai bản** | **không dùng ở cả hai bản** | quyết định thiết kế | — |
| Shimmer | animation liên tục khi tải | **không dùng ở cả hai** | **không dùng ở cả hai** | quyết định thiết kế | — |

**Nguyên tắc parity:** giao diện, thời lượng animation, hành vi placeholder và mọi cử chỉ là **mã chung**. Mỗi thành phần UI chỉ phát `ImageRequest(media, sizePx, purpose, priority)`. Flavor quyết định cách đáp ứng request. Bản Baseline có thể hiện placeholder lâu hơn hoặc giật hơn, đó là **kết quả đo**, không phải khác biệt thiết kế.

---

## 12. Định hướng thiết kế đề xuất: "Calm Canvas"

**Tóm tắt một câu:** ảnh là canvas, giao diện là lớp mỏng, nổi và yên tĩnh. Mọi chuyển động đi theo ngón tay và đều huỷ được.

**Kết hợp từ các app:**

| Lấy từ | Ý tưởng | Điều chỉnh để thành nguyên bản |
|---|---|---|
| Apple | hero transition liên tục, vuốt xuống đóng, filmstrip, Năm/Tháng/Tất cả | không dùng kính mờ. Thay bằng surface tonal đặc + viền 1px. Bộ chọn Năm/Tháng/Tất cả nằm trong thanh nổi riêng |
| Google | scrubber cạnh phải, nhấn giữ + kéo để chọn, Collections có mục Ghim | scrubber có "tick" theo năm. Ghim cố định 4 thẻ (tùy biến để P2) |
| Samsung | lưới không viền, khay ảnh đã chọn | khay là P2 |
| Aves | pipeline 2 tầng, ngưỡng an toàn byte, chip bộ lọc ở Tìm kiếm | chip lọc dùng cho màn Tìm kiếm |
| Fossify | gradient scrim thay blur | dùng cho chrome trình xem |

**Bản sắc riêng của Luma:**
- Accent **xanh ngọc (teal)**, khác cả xanh dương của Apple/Google lẫn xanh lá Fossify.
- Thanh nổi gồm **hai phần tách rời**: bộ chọn chế độ xem bên trái, điều hướng ba mục bên phải (gom về một viên khi cuộn).
- Tiêu đề ngày kiểu "Thứ Bảy, 14 thg 12" dùng ngôn ngữ Việt tự nhiên. Tiêu đề tháng có số lượng ảnh.
- Mọi icon Material Symbols Rounded, nét mảnh.

Chi tiết: [DESIGN_SYSTEM.md](../design/DESIGN_SYSTEM.md), [INTERACTION_SPEC.md](../design/INTERACTION_SPEC.md), [SCREEN_SPEC.md](../design/SCREEN_SPEC.md). Prototype tương tác: [docs/design/prototype/index.html](../design/prototype/index.html).

---

## 13. Rủi ro thiết kế

| Rủi ro | Ảnh hưởng | Giảm thiểu |
|---|---|---|
| Hero transition + pager + zoom phức tạp trong Compose | trễ tiến độ, lỗi khung hình | làm spike kỹ thuật riêng ở đầu Phase 2, có phương án fade dự phòng (áp dụng cho cả hai bản) |
| Chụm đổi mật độ giữ điểm neo | nhảy vị trí | test UI tự động: ảnh dưới ngón trước và sau đổi mức phải còn trong viewport |
| Kéo chọn + tự cuộn | chọn sai ô | hit-test bằng `layoutInfo.visibleItemsInfo`, test với 3/5/7 cột |
| Không có iPhone/Samsung để đối chiếu [Q] | cảm giác chưa tới | chủ dự án quay video app thật nếu có. Mọi thông số là tự đặt, có thể chỉnh ở CP-R |

---

## 14. Nguồn

**Apple Photos**
- 9to5Mac, "Here's everything new for Apple's Photos app in iOS 26" (23/10/2025): https://9to5mac.com/2025/10/23/heres-everything-new-for-apple-photos-in-ios-26/
- TechCrunch, "Apple brings back tabs to the Photos app in iOS 26" (9/6/2025): https://techcrunch.com/2025/06/09/apple-brings-back-tabs-to-the-photos-app-in-ios-26
- MacRumors, iOS 26 Photos guide: https://macrumors.com/guide/ios-26-photos-app
- 9to5Mac, "Here's everything new for Apple Photos in iOS 27" (16/6/2026): https://9to5mac.com/2026/06/16/heres-everything-new-for-apple-photos-in-ios-27/
- MacRumors, iOS 27 Photos guide: https://www.macrumors.com/guide/ios-27-photos-app/
- 9to5Mac, "iOS 27.2 just upgraded Apple Photos in two ways": https://9to5mac.com/2026/10/28/ios-27-2-just-upgraded-apple-photos-in-two-ways-heres-whats-new/

**Google Photos**
- 9to5Google, "Google Photos rolls out customizable redesign of your 'Collections' tab" (26/10/2026): https://9to5google.com/2026/10/26/google-photos-collections-redesign/
- 9to5Google, "Google Photos floating bottom bar on Android" (8/7/2026): https://9to5google.com/2026/07/08/google-photos-floating-bottom-bar-android/
- 9to5Google, "Google Photos floating toolbar" (iOS, 12/2/2026): https://9to5google.com/2026/02/12/google-photos-floating-toolbar/
- 9to5Google, "Material 3 Expressive toolbars": https://9to5google.com/2025/05/18/material-3-expressive-toolbars/

**Samsung Gallery**
- SamMobile, "One UI 8.5 brings instant search results and more to the Gallery app" (4/3/2026): https://www.sammobile.com/news/one-ui-8-5-gallery-instant-search-results-more/
- SammyFans, "Samsung fine-tunes Gallery app UI with One UI 9 beta" (16/5/2026): https://www.sammyfans.com/2026/05/16/samsung-fine-tunes-gallery-app-ui-with-one-ui-9-beta/
- SammyGuru, "One UI 9 Now Bar, Widgets, Gallery changes" (bản rò rỉ): https://sammyguru.com/one-ui-9-now-bar-widgets-gallery/

**Mã nguồn mở**
- Aves: https://github.com/deckerst/aves (BSD-3). File đã đọc: `android/app/src/main/kotlin/deckers/thibault/aves/decoding/ThumbnailFetcher.kt`, `RegionFetcher.kt`, `android/app/build.gradle.kts`.
- Fossify Gallery: https://github.com/FossifyOrg/Gallery (GPL-3). File đã đọc: `gradle/libs.versions.toml`.
- Immich: https://github.com/immich-app/immich. Release v1.120.0 (scrubber label), issue về placeholder và timeline: #9417, #9534, discussion #24371.
- AlternativeTo, "Immich 1.136 adds new timeline…" (7/2025): https://alternativeto.net/news/2025/7/immich-1-136-adds-new-timeline-sync-and-upload-mechanism-and-brings-widgets-to-android

**Tài liệu Android (triển khai)**
- Shared elements trong Compose: https://developer.android.com/develop/ui/compose/animation/shared-elements
- Predictive back: https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture
- Lazy grids: https://developer.android.com/develop/ui/compose/lists#lazy-grids
- Bitmap memory: https://developer.android.com/topic/performance/memory/bitmaps
- Material Symbols (Apache-2.0): https://fonts.google.com/icons
