# PLAN — Gallery Android: Tối ưu bộ nhớ và tài nguyên

> Tài liệu triển khai cho Claude Code. Phiên bản 1.1 — 17/12/2026. Chủ dự án: Nguyễn Văn Hoàng.
>
> Đề tài cuối kỳ môn Tối ưu phần mềm di động. Đây là kế hoạch phát triển và phương pháp thực nghiệm, không phải báo cáo kết quả đã đo.
>
> **Thay đổi ở v1.1:** thêm Phase R (UI/UX Research & Interaction Design) với checkpoint CP-R trước mọi triển khai UI; viết lại phạm vi chức năng theo tương tác (chụm đổi mật độ, hero transition, vuốt đóng, filmstrip, scrubber, kéo chọn, Năm/Tháng/Tất cả); thêm kịch bản benchmark S13–S19; minSdk 30; làm rõ guard của baseline và cơ chế bật/tắt kỹ thuật cho ablation. Khối lượng benchmark tool giữ nguyên; không có dashboard đo trong app.
>
> **Chế độ làm việc (chủ dự án chỉ định 17/12/2026):** CP-R đã duyệt. Claude làm lần lượt các phase tới khi có sản phẩm hoàn chỉnh; **chỉ dừng lại hỏi chủ dự án khi có gì cần thay đổi** so với plan (phạm vi, thiết kế, phương pháp đo, ngưỡng) hoặc gặp blocker thực tế (thiếu thiết bị, quyền, dung lượng). Các điểm dừng thông thường ở mỗi CP được thay bằng báo cáo ngắn trong docs/PROGRESS.md và commit; vẫn tuân thủ mọi quy tắc trung thực số liệu.
>
> **Tài liệu thiết kế đi kèm (đã duyệt CP-R):** [docs/research/UI_UX_RESEARCH.md](docs/research/UI_UX_RESEARCH.md) · [docs/design/DESIGN_SYSTEM.md](docs/design/DESIGN_SYSTEM.md) · [docs/design/INTERACTION_SPEC.md](docs/design/INTERACTION_SPEC.md) · [docs/design/SCREEN_SPEC.md](docs/design/SCREEN_SPEC.md) · prototype [docs/design/prototype/index.html](docs/design/prototype/index.html).

## 0. Chỉ thị thực thi cho Claude

- Đọc toàn bộ PLAN.md trước khi sửa hoặc tạo mã. Khảo sát repository, môi trường, thiết bị và các ràng buộc môn học trước Phase 0. Nếu repo đã có code, không xóa hoặc ghi đè vô điều kiện.
- Claude chịu trách nhiệm toàn bộ thiết kế, lập trình, kiểm thử, benchmark, tài liệu, đóng gói; Hoàng duyệt phạm vi, UI, phương pháp đo và thực hiện các thao tác cần thiết trên điện thoại thật.
- Không chỉ lập kế hoạch hay tạo skeleton: cuối mỗi phase phải có phần chạy được, kiểm tra thật và bàn giao bằng commit. Không tự tuyên bố đạt nếu chưa chạy được. Khi bị chặn vì thiếu SDK, thiết bị, quyền hoặc dung lượng, báo rõ và cung cấp lệnh tái hiện.
- Hoàn thành lần lượt các phase; dừng tại checkpoint yêu cầu chủ dự án duyệt trước khi tiếp tục. Các quyết định quan trọng ghi vào docs/DECISIONS.md; ghi trạng thái checklist trong docs/PROGRESS.md.
- Trước mỗi phase: nêu mục tiêu, file sẽ thay đổi, bài test, rủi ro. Sau phase: nêu thay đổi, lệnh và kết quả thực chạy, commit, lỗi còn tồn tại, phase tiếp theo.
- Không bịa benchmark, ảnh chụp, lỗi, log, kết quả thử nghiệm hay tính năng. Không gắn PASS cho test chưa chạy. Dùng số liệu giả lập chỉ để test tool, đánh dấu SYNTHETIC rõ ràng và loại khỏi báo cáo.
- Ưu tiên tính đúng đắn → chất lượng trải nghiệm → tối ưu đo được. Không đổi chất lượng đầu ra, dữ liệu, chức năng hay thao tác để làm số liệu đẹp.
- Không sao chép nguyên giao diện, icon, asset hoặc thương hiệu của bất kỳ ứng dụng thương mại nào (Apple Photos, Google Photos, Samsung Gallery…); chỉ tham khảo mô hình tương tác, mức hoàn thiện, và xây dựng thiết kế nguyên bản theo docs/design. Không cần tài khoản Apple, backend hoặc dịch vụ AI.
- **Không triển khai UI chính thức trước khi chủ dự án duyệt CP-R** (kết quả nghiên cứu, design system, interaction spec, screen spec, prototype). Trước CP-R chỉ được làm bootstrap kỹ thuật (Phase 0) và spike kỹ thuật không phải UI cuối.
- Mọi quyết định thiết kế phải bảo đảm Baseline và Optimized có cùng UI/UX, chức năng và chất lượng hiển thị. Component, token, animation, cử chỉ là mã chung; flavor chỉ thay implementation của `ImagePipeline` và các chính sách tài nguyên.
- Các giá trị cấu hình, thời lượng và ngưỡng bên dưới là đề xuất ban đầu. Xác nhận tại CP0 dựa trên deadline, thiết bị và phạm vi môn học. Không tự khóa phiên bản dependency theo phỏng đoán.

## 1. Mục tiêu, phạm vi và giả thuyết

### 1.1. Tên đề tài

**Nghiên cứu và thực nghiệm các kỹ thuật tối ưu bộ nhớ và tài nguyên trong ứng dụng thư viện ảnh trên nền tảng Android.**

Tên sản phẩm tạm: **Luma Gallery** (đổi được trước CP1). Tiếng Việt mặc định, thiết kế hỗ trợ thêm bản địa hóa; offline-first, không quảng cáo, không gửi media ra ngoài.

### 1.2. Sản phẩm bàn giao

1. Gallery Baseline: APK có đầy đủ chức năng cốt lõi, xử lý hình ảnh theo cách cơ bản.
2. Gallery Optimized: APK có cùng chức năng, UI, dữ liệu và luồng thao tác, khác chiến lược sử dụng tài nguyên.
3. Benchmark Tool: công cụ Python trên PC, điều khiển Android qua ADB, phối hợp Macrobenchmark/UiAutomator; xuất raw logs, CSV, JSON, biểu đồ, tổng hợp thực nghiệm.
4. Repository: source, unit/UI/integration tests, hướng dẫn cài và build, hướng dẫn chạy benchmark, tài liệu kỹ thuật.
5. Hồ sơ thiết kế: nghiên cứu UI/UX, design system, interaction spec, screen spec, prototype tương tác, ảnh tham khảo hợp lệ kèm nguồn (docs/research, docs/design).
6. Hồ sơ cuối kỳ: báo cáo phương pháp, dữ liệu thật, kết quả, thảo luận đánh đổi, ảnh chụp ứng dụng thật, slide và kịch bản demo; tạo theo mẫu trường nếu có.

### 1.3. Câu hỏi nghiên cứu

- Với thư viện ảnh lớn, downsampling, cache, phân trang, hủy request và quản lý lifecycle làm thay đổi mức RAM, CPU, tốc độ tải, jank như thế nào?
- Hiệu quả riêng rẽ/tích lũy của mỗi kỹ thuật? Hiệu quả thay đổi ra sao khi thư viện tăng kích thước, khi cuộn nhanh, khi xem lại ảnh?
- Cache đổi RAM/dung lượng lưu trữ lấy thời gian xử lý như thế nào? Đâu là cấu hình hợp lý cho thiết bị thực tế?

### 1.4. Giả thuyết và chỉ tiêu

| Chỉ số | Mục tiêu nghiên cứu đề xuất | Điều kiện |
|---|---|---|
| Peak PSS trong kịch bản cuộn | giảm >= 30% | cùng bộ ảnh lớn, cùng thao tác |
| PSS tại các mốc ổn định | giảm hoặc có đánh đổi được giải thích | cache lạnh và ấm báo riêng |
| Frame timing P95 / jank | cải thiện, không thoái lui rõ rệt | cùng refresh rate, cùng build mode |
| CPU time trong kịch bản cuộn | giảm hoặc không tăng đáng kể | so sánh theo cùng thời lượng |
| TTID / TTFD | không thoái lui rõ rệt | cold và warm startup riêng |
| Tải lại ảnh | nhanh hơn với cache ấm | kiểm soát trạng thái cache |
| Độ ổn định | không crash/ANR/OOM trên ma trận nghiệm thu | ghi mọi lần thất bại, không loại tùy ý |
| Dung lượng cache | không vượt ngân sách dài hạn sau eviction | báo RAM và disk riêng |
| Tính đúng chức năng | hai APK đạt cùng bộ test chung | không hạ chất lượng ảnh ở optimized |

Ngưỡng 30% là giả thuyết/đích tối ưu, không phải lời hứa. Nếu kết quả thực tế thấp hơn hoặc có chỉ số xấu hơn, phân tích nguyên nhân, không chỉnh baseline giả tạo. Có thể điều chỉnh ngưỡng trước khi thu bộ dữ liệu chính thức và ghi lý do.

## 2. Phạm vi chức năng (feature parity)

P0 = bắt buộc; P1 = hoàn thiện sản phẩm; P2 = stretch, chỉ thực hiện nếu P0/P1 và đo lường đạt checkpoint. Mọi chức năng đưa vào bản cuối phải có ở cả hai APK.

Chi tiết hành vi từng chức năng ở docs/design/INTERACTION_SPEC.md (mã I1–I13) và docs/design/SCREEN_SPEC.md (mã S-01–S-12).

| ID | Chức năng | Ưu tiên | Tiêu chí nghiệm thu | Spec |
|---|---|---|---|---|
| F01 | Onboarding và quyền ảnh/video | P0 | xin đúng quyền theo API 30–32 / 33 / 34+; từ chối, thu hồi, quyền giới hạn không crash; banner quyền giới hạn; hướng dẫn cấp lại | S-01, I13 |
| F02 | Library theo thời gian | P0 | lưới ảnh/video, mới nhất ở trên, header ngày (1, 3 cột) / tháng (5, 7 cột) dính, stable ID, ảnh mới xuất hiện không cần khởi động lại; tiêu đề lớn thu gọn khi cuộn | S-02, I2 |
| F03 | Chụm đổi mật độ | P0 | chụm qua 1 · 3 · 5 · 7 cột, có animation và haptic; ảnh dưới tâm 2 ngón vẫn trong viewport sau khi đổi (sai số ≤ 1 hàng); có lối thay thế trong menu cho accessibility | I1 |
| F04 | Viewer + hero transition | P0 | ảnh bay từ đúng ô ra toàn màn hình và thu về đúng ô khi đóng; khung đầu luôn là thumbnail đang có (không ô trống); vuốt ngang qua ảnh lân cận; chạm ẩn/hiện chrome, chế độ tập trung nền đen | S-06, I4, I5 |
| F05 | Zoom ảnh | P0 | chụm, chạm hai lần tại điểm chạm, pan có quán tính và lực cản mép, giới hạn max(4×, 1:1 pixel); không biến dạng; reset khi rời trang | I6 |
| F06 | Vuốt xuống để đóng + predictive back | P0 | ảnh bám tay, nền mờ theo khoảng kéo, ngưỡng 15% chiều cao hoặc vận tốc; thả dưới ngưỡng thì bật về; back hệ thống dùng cùng hiệu ứng và huỷ được | I7 |
| F07 | Albums thiết bị (bucket) | P0 | lưới 2 cột, bìa, số lượng, empty state; album detail dùng chung lưới và chụm mật độ | S-08, S-09 |
| F08 | Bộ sưu tập: Ghim + Album của tôi | P1 | Ghim (Yêu thích, Video, Ảnh chụp màn hình, Gần đây đã xóa); tạo/đổi tên/xóa album ảo (Room), thêm ảnh từ viewer hoặc chế độ chọn; xóa album không xóa ảnh | S-08, S-12 |
| F09 | Chọn nhiều + kéo chọn dãy | P1 | nhấn giữ hoặc nút Chọn; nhấn giữ rồi kéo chọn dãy liên tục, kéo ngược bỏ chọn phần vượt; tự cuộn ở mép 64dp; chọn cả ngày từ header; giữ lựa chọn khi xoay màn hình | S-05, I10 |
| F10 | Xóa/khôi phục, yêu thích, chia sẻ | P1 | `createTrashRequest` / `createDeleteRequest` / `createFavoriteRequest` (API 30+) qua hộp thoại hệ thống; snackbar hoàn tác; Sharesheet với quyền URI tạm thời | I11 |
| F11 | Info sheet | P1 | vuốt lên hoặc nút ⓘ; ngày giờ, tệp, độ phân giải, thư mục, EXIF và vị trí nếu có quyền; đọc EXIF khi mở sheet, không đọc trước | S-07, I8 |
| F12 | Năm · Tháng · Tất cả | P1 | bộ chọn trong thanh nổi; thẻ Tháng (1 ảnh lớn + 4 nhỏ), thẻ Năm (lưới 2 cột); chụm từ 7 cột sang Tháng; chạm thẻ đi sâu đúng mốc | S-03, S-04, I12 |
| F13 | Filmstrip trong viewer | P1 | dải thumbnail đồng bộ hai chiều với pager; kéo dải chỉ hiện preview, dừng ≥ 120ms mới tải ảnh nét | I9 |
| F14 | Timeline scrubber | P1 | hiện khi cuộn > 2 màn hình, nhãn tháng khi kéo, haptic qua năm, dừng đúng tháng | I3 |
| F15 | Video | P1 | badge thời lượng ở lưới; Media3 phát tại chỗ trong viewer; một player duy nhất, release khi rời trang/background | S-06 |
| F16 | Tìm kiếm và bộ lọc | P1 | tháng/năm dạng chữ, tên album/thư mục, tên tệp; chip Video/Yêu thích/Ảnh chụp màn hình/Năm nay; debounce 250ms; không hứa tìm theo nội dung | S-10 |
| F17 | Cài đặt | P1 | chủ đề, giảm chuyển động, mật độ mặc định, dung lượng cache và xóa cache (không xóa ảnh), trạng thái quyền, giới thiệu | S-11 |
| F18 | Accessibility & trạng thái | P0 | content description, vùng chạm ≥ 48dp, font 200%, TalkBack (custom action cho chụm), landscape, loading/error/retry/empty không shimmer | DESIGN_SYSTEM §3, I13 |
| F19 | Zoom vùng ảnh cực lớn (tiles) | P2 | chỉ decode vùng cần thiết; ảnh gốc không thay đổi; fallback an toàn | I6, O7 |
| F20 | Khay xem nhanh ảnh đã chọn | P2 | chạm bộ đếm mở sheet lưới ảnh đã chọn, bỏ chọn được | I10 |
| F21 | Lưới mosaic giữ tỉ lệ | P2 | tùy chọn bố cục; layout tính từ metadata, không decode để đo | UI_UX_RESEARCH §4 |
| F22 | Tùy biến Bộ sưu tập | P2 | sắp xếp lại, ẩn mục | S-08 |
| F23 | Chỉnh sửa cơ bản | P2 | crop/rotate, lưu bản sao qua MediaStore, không ghi đè | — |

Ngoài phạm vi: cloud sync, nhận diện mặt, tìm kiếm bằng AI, bộ editor nâng cao, ứng dụng iOS native, duplicate detection toàn bộ thư viện, mã hóa vault, slideshow âm nhạc, tài khoản người dùng. Không tự mở rộng khi deadline chưa rõ.

## 3. UI/UX và chất lượng sản phẩm

Thiết kế dựa trên nghiên cứu Apple Photos (iOS 26–27), Google Photos (7.9x), Samsung Gallery (One UI 8.5–9), Aves, Fossify Gallery và Immich (docs/research/UI_UX_RESEARCH.md). Hướng thiết kế **"Calm Canvas"**: ảnh là canvas, chrome là lớp mỏng nổi và yên tĩnh, mọi chuyển động bám tay và huỷ được. Thiết kế nguyên bản cho Android, chờ duyệt ở CP-R.

### 3.1. Design system (chi tiết: docs/design/DESIGN_SYSTEM.md)

- Nền neutral gần trắng / gần đen, **một accent xanh ngọc** (`#0F8C7E` / `#3CC9B5`) chỉ cho trạng thái; không dùng dynamic color để screenshot và demo nhất quán.
- Font hệ thống, thang chữ 8 mức; lề chữ 16dp; khoảng cách ô 2dp (1, 3 cột) / 1dp (5, 7 cột), lưới tràn viền, ô không bo góc; thẻ album bo 16dp.
- Icon Material Symbols Rounded (Apache-2.0), chỉ đóng gói icon dùng thật. Không dùng SF Symbols hay biểu tượng thương hiệu.
- Navigation 3 mục **Ảnh · Bộ sưu tập · Tìm kiếm** trên **thanh nổi dạng viên thuốc**; bộ chọn **Năm · Tháng · Tất cả** là viên riêng bên trái (chỉ ở tab Ảnh); thanh thu gọn khi cuộn xuống. Cài đặt trong menu ⋮.
- Motion tokens và spring cố định trong `core/designsystem/Motion.kt` (hero 320ms, đóng 280ms, fade ảnh 120ms, đổi mật độ 240ms…); haptic ở các mốc cử chỉ; tùy chọn **Giảm chuyển động** áp dụng giống nhau ở hai flavor.
- **Quyết định thiết kế vì tài nguyên, áp dụng cho cả hai flavor:** không blur thời gian thực (`RenderEffect`) cho chrome, dùng nền tonal 92% hoặc gradient scrim; không shimmer khi tải, dùng placeholder tĩnh; không autoplay video trong lưới.
- Không màn hình rỗng thiếu giải thích, không dữ liệu demo giả trên bản sử dụng thật, không button vô tác dụng.

### 3.2. Màn hình và luồng (chi tiết: docs/design/SCREEN_SPEC.md)

| Mã | Màn hình | Thành phần chính |
|---|---|---|
| S-01 | Onboarding, quyền | minh họa, cam kết offline, toàn quyền / chọn một số ảnh / từ chối → mở Cài đặt |
| S-02 | Ảnh – Tất cả | tiêu đề lớn thu gọn, header ngày/tháng dính, lưới 1/3/5/7 cột, badge video, tim yêu thích, scrubber, banner quyền giới hạn |
| S-03, S-04 | Ảnh – Tháng, Năm | thẻ Tháng (1 lớn + 4 nhỏ), thẻ Năm (lưới 2 cột), đi sâu đúng mốc |
| S-05 | Chế độ chọn | thanh trên "Đã chọn N", thanh hành động nổi (chia sẻ, thêm album, yêu thích, xóa), chọn theo ngày |
| S-06 | Viewer | hero, pager, zoom/pan, vuốt đóng, chrome trên gradient scrim, filmstrip, chế độ tập trung, video tại chỗ |
| S-07 | Info sheet | metadata, EXIF, vị trí (nếu có quyền), album chứa ảnh |
| S-08, S-09 | Bộ sưu tập, Album detail | Ghim, Album của tôi, Trên thiết bị; tạo/đổi tên/xóa album ảo; Gần đây đã xóa với số ngày còn lại |
| S-10 | Tìm kiếm | ô tìm, chip lọc, kết quả album + lưới theo ngày, không kết quả |
| S-11 | Cài đặt | chủ đề, giảm chuyển động, mật độ mặc định, cache, quyền, giới thiệu; không hiển thị số liệu đo |
| S-12 | Sheet thêm vào album | danh sách album + album mới |

Luồng nghiệm thu: mở app → cho phép ảnh → duyệt ngày → **chụm đổi 3→5→7→Tháng→7** → mở ảnh (hero) → zoom/chạm hai lần → vuốt ngang → kéo filmstrip → yêu thích → **vuốt xuống đóng về đúng ô** → kéo scrubber tới năm trước → **nhấn giữ + kéo chọn 20 ảnh** → thêm vào album mới → Bộ sưu tập → album vừa tạo → Tìm "tháng 3" → Cài đặt. Xóa/khôi phục chỉ dùng ảnh fixture D06.

### 3.3. UI quality gate CP-R / CP1 / CP5 / CP6

- **CP-R: ĐÃ DUYỆT ngày 17/12/2026** (chủ dự án duyệt toàn bộ theo đề xuất, ghi ở docs/DECISIONS.md): hướng "Calm Canvas" + accent xanh ngọc; mới nhất ở trên; **tự viết `Modifier.zoomable`** (đề xuất mặc định là tự viết; chỉ chuyển sang phần cử chỉ của Telephoto nếu spike Phase 2 cho thấy không ổn định, và phải hỏi lại chủ dự án); hoãn decode khi cuộn nhanh thuộc O5, chỉ ở Optimized.
- **CP1:** mockup độ trung thực cao (Compose preview hoặc ảnh chụp từ app thật) cho Library, Viewer, Collections, Search, Settings ở light/dark, khớp spec đã duyệt; chủ dự án duyệt trước khi polish.
- Screenshot thực tế trên ít nhất một kích thước điện thoại; emulator thêm kích thước nhỏ/landscape nếu có.
- Cả hai APK phải có cùng layout, ảnh hiển thị, animation và thao tác; chỉ khác label launcher/about để phân biệt.
- Không cắt text, chồng status/nav bar, placeholder treo, vùng chạm quá nhỏ, ảnh nhảy vị trí khi tải. Chấp nhận chênh lệch tốc độ tải do tối ưu, không chấp nhận sai ảnh hoặc giảm chất lượng nhìn thấy.

## 4. Stack và kiến trúc

- Native Android, Kotlin, Jetpack Compose + Material 3 (custom theme), Gradle Kotlin DSL, version catalog, JDK theo AGP.
- MediaStore / ContentResolver, Kotlin Coroutines & Flow, Room cho dữ liệu album ảo/yêu thích nếu app quản lý riêng, DataStore cho settings, ExifInterface, Media3 cho video, Navigation Compose, Paging 3 hoặc keyset paging có test.
- Custom image pipeline sử dụng ImageDecoder / BitmapFactory; dùng chung decoder adapter giữa các variant. Không dùng Coil/Glide để vô tình thay thế phần nghiên cứu. Có thể thêm nhánh reference Coil riêng sau benchmark chính nếu đủ thời gian.
- UI: `SharedTransitionLayout` + `sharedElement` cho hero transition; `HorizontalPager` cho viewer; `PredictiveBackHandler` cho back hệ thống; `LazyVerticalGrid` với header dính tự vẽ bằng overlay (LazyGrid không có `stickyHeader`); edge-to-edge bắt buộc. Zoom: tự viết `Modifier.zoomable` hoặc module cử chỉ của Telephoto (chỉ cử chỉ, không dùng phần tải ảnh), chốt ở CP-R.
- **Min SDK 30 (Android 11)**: có sẵn `createTrashRequest`, `createDeleteRequest`, `createFavoriteRequest`, `IS_TRASHED`, `IS_FAVORITE`, không cần nhánh tương thích API 29. Target/compile SDK chọn stable phù hợp thiết bị và SDK có thật; test thêm API 33/34+ nếu có emulator. Không dùng API cao hơn minSdk mà thiếu version guard (ví dụ haptic `SEGMENT_TICK` API 34).
- Python 3.x trên PC; dùng subprocess gọi ADB, argparse/stdlib, pandas/matplotlib nếu cần; pin dependency; hỗ trợ Windows (PowerShell) và Linux nếu thuận tiện.
- AndroidX Macrobenchmark + UIAutomator để đo startup/frame và thao tác nhất quán; Android Studio Profiler + Perfetto để phân tích nguyên nhân. Thiết kế benchmark chạy bên ngoài tiến trình app; không thêm dashboard giám sát vào APK nộp.

### 4.1. Một project, hai APK

Gradle product flavors dimension `pipeline`: `baseline`, `optimized`, package dự kiến `vn.edu.lumagallery.baseline` và `vn.edu.lumagallery.optimized`. Cài song song, label Luma Baseline / Luma Optimized, cùng version và config còn lại.

Build types: debug để phát triển/heap dump; release để nộp; benchmark tương đương release, non-debuggable + profileable nếu phù hợp để thu đo. Cấu hình R8, compilation mode, signing, ABI, target SDK tương đương giữa hai biến thể. Manifest benchmark có thể khác release nhưng phải cùng điều kiện A/B. Không commit keystore/private key.

### 4.2. Cấu trúc đề xuất

```text
gallery/
  PLAN.md
  README.md
  CLAUDE.md
  gradle/libs.versions.toml
  app/
    src/main/
      java/.../
        app/                  # DI composition root, navigation, lifecycle
        core/model/           # MediaItem, Album, ImageRequest, etc.
        core/designsystem/    # theme, tokens, components
        data/media/           # MediaStore adapter, content observer
        data/local/           # Room, DataStore
        domain/               # contracts, use cases
        image/common/         # ImagePipeline, Decoder, result/error
        feature/library/
        feature/collections/
        feature/viewer/
        feature/search/
        feature/settings/
      res/
    src/baseline/             # baseline pipeline/DI, label
    src/optimized/            # optimized pipeline/DI, label
    src/test/                 # shared tests + flavor tests where appropriate
    src/androidTest/
  macrobenchmark/             # independent instrumentation
  benchmark/
    runner.py
    adb_client.py
    scenarios/
    config.example.json
    parsers/
    report.py
    tests/
    requirements.txt
    README.md
  dataset/
    generate.py
    manifest.schema.json
    README.md
  docs/
    research/UI_UX_RESEARCH.md
    research/references/      # ảnh tham khảo hợp lệ + SOURCES.md
    design/DESIGN_SYSTEM.md
    design/INTERACTION_SPEC.md
    design/SCREEN_SPEC.md
    design/prototype/index.html
    DECISIONS.md
    PROGRESS.md
    ARCHITECTURE.md
    UX.md
    EXPERIMENT_PROTOCOL.md
    OPTIMIZATION_LOG.md
    TEST_MATRIX.md
    HANDOVER.md
  results/                    # local raw/output; avoid large files in Git
```

Không over-engineer multi-module; tách thêm module khi có lý do. Dùng manual DI hoặc Hilt nếu thật sự cần; một pipeline singleton cho mỗi tiến trình. Không lưu bitmap trực tiếp trong Room, ViewModel state toàn thư viện, SavedStateHandle hay Bundle.

### 4.3. Contracts

```kotlin
// Pseudocode, Claude điều chỉnh sau khảo sát
data class ImageRequest(
    val media: MediaRef, val widthPx: Int, val heightPx: Int,
    val purpose: Purpose, val priority: Priority
)
interface ImagePipeline {
    suspend fun load(request: ImageRequest): ImageResult
    fun trimMemory(reason: TrimReason)
    suspend fun clearDiskCache()
}
interface MediaRepository {
    // expose common UI paging/collection contract
    fun observeLibrary(query: LibraryQuery): Flow<LibraryPage>
    suspend fun getDetails(id: MediaId): MediaDetails
}
```

Use case/UI gọi contract chung, không chứa nhánh if baseline/optimized rải rác. Flavor provider chọn implementation. Cancellation propagate đúng, không nuốt CancellationException; dispatch IO/decode có giới hạn. Stable keys và request identity gồm URI/volume + version + size + transform.

## 5. Dữ liệu, quyền và bảo toàn ảnh

- Chỉ dùng ContentResolver/MediaStore URI; không giả định đường dẫn file tuyệt đối hoặc quyền truy cập toàn bộ thiết bị.
- Với Android 13+ dùng quyền media granular theo loại, Android 14+ xử lý quyền ảnh/video được chọn và thay đổi tập quyền theo target SDK; Android 11–12 dùng `READ_EXTERNAL_STORAGE`. Tra tài liệu Android hiện hành trước triển khai; kiểm thử full/limited/denied/revoked. Không dùng MANAGE_EXTERNAL_STORAGE.
- Query projection tối thiểu: ID, volume, MIME, display name, width/height, date taken/modified, size, bucket, duration khi cần. Cursor/stream/descriptor đóng bằng use/finally; không giữ Context Activity long-lived.
- Quan sát thay đổi media, refresh có debounce; stable sort (date + unique ID), xử lý timestamp thiếu; invalidation khi media đổi/xóa/quyền bị thu hồi. Không hiển thị thumbnail đã cache của file người dùng không còn cấp quyền.
- Xóa, trash, favorite: dùng `MediaStore.createTrashRequest` / `createDeleteRequest` / `createFavoriteRequest` với hộp thoại xác nhận hệ thống; xử lý hủy thao tác; UI cập nhật lạc quan và hoàn tác nếu người dùng từ chối. Trash/restore phụ thuộc khả năng provider, hiển thị trạng thái đúng. Không làm hành vi xóa hàng loạt tự động.
- **Yêu thích dùng cờ `IS_FAVORITE` của MediaStore** (đồng bộ với các app gallery khác trên máy, không cần bảng riêng). Album ảo bằng Room liên kết ID + volume; xóa album ảo không xóa ảnh. Không copy file vào bộ nhớ riêng trừ khi user yêu cầu xuất bản chỉnh sửa.
- Không INTERNET permission nếu không có nhu cầu; không tải ảnh người dùng ra mạng, không ghi đường dẫn/EXIF nhạy cảm trong logs. Cache nằm trong app-private storage, có cap, dọn khi mất quyền.
- EXIF/HEIC/JPEG orientation, PNG transparency, ảnh hỏng/unsupported, file mất, video thumbnail phải có test/fallback. Metadata vị trí có thể bị redaction theo quyền; không xin quyền dư thừa.

## 6. Thiết kế baseline và optimized

### 6.1. Nguyên tắc baseline trung thực

Baseline đại diện app cơ bản nhưng chạy đúng: Compose LazyVerticalGrid, truy vấn media hợp lệ, xử lý IO ngoài main thread, đóng tài nguyên, không deliberate leak, không cố giữ hàng nghìn bitmap, không sleep, không gây OOM chủ ý, không tắt animation chỉ ở optimized. Cả hai có cùng giới hạn an toàn request/ảnh cực lớn để không làm hỏng thiết bị. Baseline có thể dùng full-resolution decode đối với ảnh thông thường trong grid, sau đó scale render; phải ghi ngưỡng safety fallback/cases và số lần xảy ra. Không decode đồng thời số lượng vô hạn.

**Guard an toàn của baseline không được downsample.** Guard chỉ gồm: (1) giới hạn số decode đồng thời; (2) với ảnh vượt ngưỡng byte (ví dụ bitmap dự kiến > 128 MiB), **từ chối và hiện placeholder lỗi** thay vì thu nhỏ; mỗi lần guard kích hoạt ghi log và đếm. Nếu baseline thu nhỏ ảnh để tránh OOM thì nó đã chứa một phần O1 và kết quả so sánh bị lẫn.

**Contract chung giữa UI và pipeline.** Mọi component phát `ImageRequest(media, sizePx, purpose, priority)` với `purpose ∈ {GRID, STRIP, COVER, VIEWER_PREVIEW, VIEWER_FULL, ZOOM_TILE}` và `priority ∈ {VISIBLE, VIEWER_NEIGHBOR, PREFETCH}`; UI còn phát `ScrollHint` (vận tốc cuộn, đang kéo scrubber/filmstrip). Hai flavor nhận cùng request và hint; Baseline được phép bỏ qua `purpose`/`priority`/`ScrollHint`, Optimized dùng chúng. Bảng ánh xạ từng cơ chế UI → rủi ro tài nguyên → kỹ thuật O → kịch bản đo: UI_UX_RESEARCH.md mục 11.

| Hạng mục | Baseline | Optimized |
|---|---|---|
| Metadata | tải danh sách metadata gọn 1 lần vào RAM (không decode cả thư viện) | keyset/paging theo sort ổn định, chỉ query page cần thiết |
| Grid | lazy composition, decode bản lớn theo nhu cầu, guard an toàn | decode sát bounds hiển thị, size buckets |
| Cache | chỉ state các view đang active, không cache bitmap reuse chuyên dụng | byte-bounded LRU, disk thumbnail cache có giới hạn |
| Request | hủy request khi view dispose, giới hạn concurrency an toàn, xử lý async | coalescing in-flight, ưu tiên viewport, hủy/debounce, bounded prefetch |
| Viewer | decode ảnh đủ chi tiết, giữ ít trang lân cận an toàn | progressive preview + screen target, zoom theo mức/tiles nếu đạt P2 |
| Lifecycle | giải phóng tài nguyên cơ bản, không leak | shrink cache theo window/RAM tier, evict khi không visible, trim theo lifecycle |
| Video | Media3 với đúng lifecycle, thumbnail cơ bản | target-size thumbnail, reuse có giới hạn, không giữ nhiều player |
| Metadata I/O | query chuẩn, refresh toàn danh sách khi cần | page/refresh theo invalidation, projection tối ưu, tránh thao tác dư |

Không gọi MediaStore.loadThumbnail ở baseline rồi tuyên bố chưa downsampling nếu API tự tạo thumbnail; ghi rõ đường decode thực tế. Giữ bitmap config/decoder/orientation/output hợp lý và giống nhau khi thử riêng downsampling; tối ưu hardware bitmap nếu nghiên cứu riêng, đo cả graphics memory.

### 6.2. Kỹ thuật O1 — Target-size decoding

- Lấy actual layout bounds px, không nhầm dp với px; giữ aspect ratio, crop/fill cùng cách ở hai variant. Decode ở kích thước đủ cho tile (không upscale ảnh nguồn).
- ImageDecoder target size hoặc BitmapFactory bounds + inSampleSize; tránh decode full rồi resize tạo thêm peak buffer. EXIF orientation kiểm tra bằng fixtures.
- Ví dụ ARGB_8888: 4000×3000×4 = 45,78 MiB; 300×225×4 = 0,257 MiB. Đây là payload bitmap lý thuyết, không phải PSS; allocation/stride/config/graphics overhead khác.
- Viewer: preview thumbnail ngay khi có rồi chuyển ảnh phù hợp màn hình; khi zoom, request size lớn hơn có giới hạn; ảnh cực lớn có thể P2 tiled.
- Test: kích thước decode, orientation, aspect ratio, chất lượng hiển thị, ảnh cực lớn, decoder error, timeout/cancel. Đo PSS/CPU/frame trước sau.

### 6.3. O2 — Memory cache + single-flight

- LruCache key gồm ID/volume + revision (dateModified/size hoặc generation phù hợp) + target bucket + transform + config. Byte budget theo allocationByteCount, không dùng số lượng item.
- Budget khởi đầu minh họa: min(2 × width × height × 4, 0,15 × memoryClassBytes) trong foreground; giảm với low-RAM. Đo và điều chỉnh, tính tổng cả active bitmaps không cache. Giới hạn khi resize/orientation/window thay đổi.
- Coalesce request đồng key; từng consumer có lifecycle riêng, cancellation một consumer không hủy request còn người khác cần; hủy task khi refcount 0 nếu khả thi. Không recycle bitmap đang được renderer giữ.
- Test eviction/order, bound, concurrent loads, invalidation, canceled subscribers. Đo warm revisit và peak RAM.

### 6.4. O3 — Disk thumbnail cache

- Cache file đã downsample, key hash, ghi temp + atomic rename, không lưu file nguồn; định dạng/chất lượng đủ cho UI, PNG khi cần alpha, không đổi file gốc.
- Cap đề xuất 64 MiB, max item và eviction LRU, xử lý thấp bộ nhớ lưu trữ và lỗi I/O; không write cache trên main thread. Clear cache an toàn, kiểm tra schema/version và MIME.
- Không tạo thumbnail cho cả dataset ngay startup. Cân nhắc disk cache có ích không vì ảnh nguồn đã local; đo cả phí encode/ghi disk, nếu không có lợi ghi kết luận và có thể disable trong cấu hình final.
- Test corrupted cache, restart, cap/eviction, invalidation, quyền thu hồi, disk full. Đo cold-app/warm-disk và disk growth.

### 6.5. O4 — Paging metadata

- Query theo batch khởi đầu 100–200 rows, projection chung, stable keyset (date + ID) hoặc PagingSource theo giới hạn thực tế provider. Không query toàn bộ rồi gọi đó là paging. Xử lý invalidation giữa page, duplicate/missing ID, scroll anchor, search/filter.
- Nếu provider không support limit hiệu quả, ghi fallback/giới hạn; không giả lập thành công. Album counts cần aggregate phù hợp hoặc cập nhật dần có kiểm chứng.
- Test với 100/1k/5k/10k: cùng tập ID và thứ tự so baseline, refresh khi insert/delete, không load all khi chưa cần. Đo startup và metadata heap.

### 6.6. O5 — Scheduling, cancellation và prefetch

- Decode dispatcher có semaphore/limitedParallelism, khởi đầu 2 worker (đo trên device); ưu tiên visible > viewer-neighbor > prefetch. Prefetch chỉ 1 vùng screen nhỏ, có budget; giảm khi cuộn nhanh hoặc low-RAM.
- Request đổi theo ID/size, cancel khi card out-of-view hoặc navigation; kiểm tra stale result không ghi ảnh sai. Nhiều decoder không thể interrupt tức thì: bỏ kết quả cũ, chặn hàng chờ và giải phóng tự nhiên. Không tuyên bố native decode dừng nếu không chứng minh.
- Dùng `ScrollHint`: khi vận tốc cuộn > 6000 px/s hoặc đang kéo scrubber, hoãn decode ô mới, phát request khi chậm lại/dừng ≥ 120ms; khi kéo filmstrip, viewer chỉ hiện `VIEWER_PREVIEW`, dừng ≥ 120ms mới phát `VIEWER_FULL`. Dải thumbnail dùng chung bucket kích thước với lưới 7 cột để trúng cache.
- Đổi mật độ lưới: dùng ảnh ở bucket gần nhất đang có làm placeholder tức thì, request bucket mới với ưu tiên VISIBLE.
- Giữ UI thread chỉ render/state. Kiểm tra fast scroll, reverse scroll, tap giữa lúc load, thay đổi grid mật độ, kéo scrubber, kéo filmstrip. Đo frame P95, CPU, peak.

### 6.7. O6 — Lifecycle & adaptive budgeting

- Một process-wide loader; không giữ Activity, listener, cursor hoặc player sau destroy; register/unregister ContentObserver.
- Trim cache khi UI hidden/process stop (phù hợp hành vi callback Android hiện hành), low-memory policy theo thiết bị; không gọi System.gc định kỳ hoặc ép GC trước mỗi phép đo chính.
- Khi vào viewer giữ ảnh hiện tại + lân cận giới hạn; release khi rời. Video một active player, không preload toàn bộ video; đúng lifecycle ngay cả khi background/orientation.
- Test 50–100 open/back, rotation, home/resume, permission revoke, app sống lâu; heap dump/debug khi nghi leak. Không đánh giá leak bằng một điểm RAM không giảm tức thì (GC/cache hợp lệ).

### 6.8. O7 — Tiled decoding (P2)

Nếu đủ thời gian: BitmapRegionDecoder/adapter đọc vùng viewport theo mức zoom, tile cache byte-bounded, hủy tile cũ, EXIF/rotation đúng; fallback ảnh screen-size và thông báo nếu định dạng không hỗ trợ. So sánh zoom với cùng vùng, độ chi tiết và ảnh gốc. Không để P2 cản P0/P1.

### 6.9. Ablation và theo dõi nguyên nhân

- Flavor baseline khóa sau CP2 (chỉ sửa lỗi chung cho cả hai); optimized áp dụng O1→O6 từng bước. Lưu commit/tag hợp lệ và config thực tế.
- Đo cumulative (B, O1, O1+O2, ... full) bằng **policy flags đọc từ intent extra lúc khởi động, chỉ có ở build type `benchmark` của flavor optimized** (ví dụ `am start ... --es lumaOpt "O1,O2"`). Macrobenchmark/runner truyền cấu hình; app ghi cấu hình thực tế vào trace section và logcat ở lần khởi động để runner lưu lại. Build `release` bỏ qua extra này và luôn bật toàn bộ kỹ thuật đã chốt. Không đổi flags bằng tay giữa lượt đo chính thức; output config snapshot.
- Nếu đủ thời gian, đo full-minus-one cho kỹ thuật quan trọng; hiệu ứng tương tác khiến cumulative delta không đồng nghĩa đóng góp độc lập. Trong báo cáo ghi giới hạn.
- Với mỗi O: ghi bottleneck bằng trace/profiler trước, giả thuyết, code, test, kết quả thử, quyết định giữ/bỏ, đánh đổi. Không bắt buộc giữ kỹ thuật gây hại chỉ để có danh sách dài.

## 7. Công cụ benchmark bên ngoài (sản phẩm thứ ba)

### 7.1. Kiến trúc

```text
PC: Python CLI
  -> validate device / build / fixture / permission / config
  -> ADB + UIAutomator/Macrobenchmark (independent test process)
  -> run scenario on baseline OR optimized
  -> collect dumpsys / metric JSON / logcat / optional Perfetto trace
  -> parse & validate
  -> immutable raw logs + CSV/JSON summary + PNG/SVG charts
```

App production không nhúng Performance Monitor hay timer định kỳ để hiển thị RAM. Macrobenchmark module nằm ngoài tiến trình target. Có thể có test tags/trace sections tối thiểu giống nhau ở cả hai flavor để định vị thao tác và TTFD. Heap dump và profiling chi tiết là diagnostic run riêng, không trộn với kết quả chính.

### 7.2. CLI dự kiến (lệnh thiết kế, chưa tồn tại)

```powershell
# Windows; có thể dùng python thay cho py -3 trên Linux
py -3 benchmark/runner.py doctor --serial DEVICE_SERIAL
py -3 dataset/generate.py --count 1000 --seed 2026 --output fixtures/1000
py -3 benchmark/runner.py install-fixtures --dataset fixtures/1000 --serial DEVICE_SERIAL
py -3 benchmark/runner.py validate-fixtures --dataset fixtures/1000 --serial DEVICE_SERIAL
py -3 benchmark/runner.py run --config benchmark/config.local.json --scenario scroll --runs 7
py -3 benchmark/report.py --input results/RUN_ID --output results/RUN_ID/report
```

- doctor: adb version, device list, serial, SDK, battery/thermal state đọc được, free space, APK/package/version/build type, hỗ trợ công cụ, permission và thông tin cần xác nhận; fail-fast với lỗi dễ hiểu.
- install-fixtures: preview số lượng/dung lượng, xác nhận rõ trước khi ghi; không tác động ảnh cá nhân; dùng collection riêng, importer test hoặc cơ chế MediaStore được kiểm chứng; xác minh scan xong. Không dùng root.
- validate-fixtures: count/ID logical/hash theo manifest, mime/type/độ phân giải, album/test folder; kiểm tra hai flavor nhìn cùng tập dữ liệu. Không truy cập ảnh cá nhân để đem vào báo cáo.
- run: tạo run ID, randomize/counterbalance thứ tự A/B theo seed và khối, chạy tuần tự, các lần chuẩn bị/đo/trích xuất tách bạch. Có retry hữu hạn cho lỗi hạ tầng với log; app crash/OOM/ANR là outcome, không retry để che.
- report: chỉ đọc raw data đã có và provenance, không sửa dữ liệu; ghi số thành công, lỗi, N/A, sample count, method, median/IQR, % change, biểu đồ và thông tin điều kiện đo. Không dùng chart giả.

Config chứa: deviceSerial, baseline/optimized package, APK + sha256, buildType, datasetId, scenario IDs, repetitions, warmup, cache condition, sampling interval, thermal policy, timeouts, seed, compilation mode, expected media count. Tool phải in plan trước khi run, có --dry-run và --help; option tên có thể thay đổi tại Phase 0.

### 7.3. Nguồn đo và định nghĩa metrics

| Metric | Công cụ | Đơn vị / định nghĩa |
|---|---|---|
| Total PSS tại mốc | adb shell dumpsys meminfo -a PACKAGE | KiB chuyển sang MiB / 1024; ghi swap PSS và RSS nếu có |
| Peak sampled PSS | cùng nguồn, mẫu định kỳ | max của các mẫu quan sát được, không gọi là peak tuyệt đối |
| Heap categories | meminfo + Memory Profiler | resident Java/Native/Graphics nếu có; allocation heap dump ghi riêng |
| CPU | process CPU time từ Perfetto/sched hoặc nguồn ADB hợp lệ | CPU ms / kịch bản và CPU% có định nghĩa rõ (100% = một core nếu nguồn theo quy ước này) |
| Startup TTID, TTFD | Macrobenchmark StartupTimingMetric | ms; reportFullyDrawn đúng lúc dữ liệu đầu sẵn sàng |
| Scroll P50/P95/P99 | Macrobenchmark FrameTimingMetric | frame CPU duration ms; frame overrun API hỗ trợ; jank theo deadline |
| Crash/ANR/OOM | logcat / exit info nếu hỗ trợ | số lần lỗi theo scenario, giữ evidence |
| Disk cache | kích thước cache có quyền truy cập hợp lệ | MiB, before/after; loại dataset và app binaries |
| APK size | file trên PC | MiB; cùng ABI/config, số liệu phụ |
| Video/zoom latency | UIAutomator/trace semantic milestone | ms; xác định cùng điều kiện render hoàn thành |
| Battery/energy (P2) | PowerMetric / Perfetto power rails nếu hỗ trợ | đơn vị công cụ; không suy Wh từ % pin vài phút |

PSS là phần RAM tỷ lệ theo chia sẻ; không đồng nhất với kích thước Java heap hoặc byte bitmap. CPU/GPU thiếu nguồn tin cậy thì N/A. Không dùng FPS trung bình duy nhất thay cho phân phối frame time; 60/90/120 Hz có deadline khác. Không ghi % GPU hay năng lượng nếu thiết bị không có phép đo. Disk cache trong app-private storage: với release không giả định run-as; nếu không thể đo ngoài bằng quyền hợp lệ, dùng diagnostic build tương đương hoặc test utility chỉ xuất kích thước, tách rõ khỏi phép đo chính và đối chiếu hành vi.

### 7.4. Thu thập và kiểm tra dữ liệu

- Macrobenchmark đo startup và frame trong các run ít overhead; PSS sampling chạy trong lượt riêng với cùng scenario để meminfo không gây bias cho timing. Đề xuất lấy mẫu 1–2 giây nếu pilot chứng minh chấp nhận được; ghi timestamp thực và overhead. Mốc ổn định đo sau điều kiện chờ giống nhau.
- CLI hỗ trợ nhiều format dumpsys theo Android, parser có test fixture từ log đã thu trên device; lỗi parse = N/A + lý do, không mặc định 0. Không dùng root, không xóa file hệ thống, không reset kernel cache.
- Raw filename: run_id/flavor/scenario/iteration/raw/...; không overwrite run cũ. Lưu JSON machine-readable từ Macrobenchmark và trace liên quan; chụp minh chứng nếu ảnh fixture.
- CSV columns tối thiểu: run_id, timestamp, commit_sha, apk_sha256, device_model, api, ram_tier, refresh_rate, dataset_id, media_count, flavor, opt_config, scenario, iteration, cache_state, compilation_mode, metric, value, unit, status, reason, source_file.
- Thống kê trong từng condition; median từng variant, IQR, min/max, số lần thành công/tổng, chênh lệch tuyệt đối. Có thể báo paired difference theo block, bootstrap nếu hiểu đúng. Công thức giảm % = (median B - median O)/median B × 100 khi B > 0; số âm là tăng. Jank rate dùng điểm phần trăm khi so trực tiếp. Không tính % với mẫu N/A/0.
- Biểu đồ: box/strip cho lặp, đường PSS theo thời gian, bar median kèm IQR theo quy mô, startup và frame P95, disk tradeoff, ablation. Không dùng trục hoặc scale gây hiểu lầm.

## 8. Bộ dữ liệu thực nghiệm

Dữ liệu test tạo bằng script deterministic (seed cố định), hoặc ảnh được phép sử dụng; không lấy ảnh riêng tư của người dùng. Tạo ảnh đủ đa dạng nội dung/độ nén, không chỉ cùng một ảnh copy hoặc toàn màu phẳng. File ảnh gốc của dataset không thay đổi giữa hai ứng dụng.

| Dataset | Số lượng | Mục đích |
|---|---:|---|
| D00 | 0 | empty & startup |
| D01 | 100 | smoke và thư viện nhỏ |
| D02 | 1.000 | main benchmark |
| D03 | 5.000 | main stress |
| D04 | 10.000 | scalability nếu đủ disk/thời gian |
| D05 | 20–50 ảnh edge + một số video | EXIF rotate, PNG alpha, HEIC nếu có, rất lớn, ảnh hỏng, video |
| D06 | 30–100 ảnh tách riêng | xóa/khôi phục, sửa metadata, permission test |

- Khởi đầu D01–D03 chủ yếu JPEG kích thước hỗn hợp (ví dụ 30% 1080p, 50% 12MP, 20% khác 4K/ảnh nhỏ). PNG/HEIC/video dùng bộ edge riêng hoặc nhóm có ghi rõ. Đừng gọi dữ liệu tạo bằng script là camera photos thực tế.
- Manifest mỗi file: fixture ID, relative path, sha256, width/height, mime, byte size, date/album, EXIF orientation nếu biết. Manifest hash và thống kê phân bố độ phân giải/nén.
- Tính dung lượng thực tế trước khi sinh/copy 5k/10k; giới hạn yêu cầu còn free space an toàn theo cấu hình thiết bị. D04 không bắt buộc nếu thiếu tài nguyên, nêu giới hạn trong report.
- Cài từng dataset vào folder/collection riêng, trước khi đổi dataset chỉ dọn đúng fixture theo manifest với xác nhận. Không adb rm vào DCIM/Pictures chung hay factory reset. Tốt nhất dùng thiết bị test hoặc profile dành riêng.
- Nếu thiết bị có ảnh cá nhân, tránh chụp/thu log của chúng; dùng tập quyền chọn phù hợp hoặc collection benchmark được lọc giống nhau ở cả APK qua test setup. Kết quả chỉ có giá trị đối với tập nhìn thấy đó, ghi rõ giới hạn.
- Kiểm tra file/dataset không đổi sau benchmark. Với test xóa/chỉnh sửa, dùng D06 riêng và restore trạng thái trước từng biến thể.
- Không commit dataset lớn; chỉ script, manifest mẫu và giấy phép/nguồn.

## 9. Ma trận thực nghiệm

### 9.1. Các scenario

| ID | Kịch bản cố định | Dataset | Metrics chính |
|---|---|---|---|
| S01 | Cold startup → thư viện hiển thị ảnh đầu | D01/D02/D03 | TTID, TTFD, PSS mốc |
| S02 | Warm startup cùng điều kiện | D02 | TTID/TTFD |
| S03 | Cuộn cùng chuỗi gesture trong 60 giây | D02/D03, D04 tùy chọn | frame P95/P99, jank, CPU, peak PSS |
| S04 | Cuộn xuống rồi quay lại đúng nhóm ảnh, lặp | D02 | time to display, PSS, CPU, disk |
| S05 | Mở 30 ảnh liên tiếp, swipe và back | D02 | latency, peak PSS, CPU, frame |
| S06 | Zoom tới cùng vùng và mức của ảnh lớn | D05 | render latency, PSS, chất lượng |
| S07 | 50–100 lần mở/back + home/resume/rotation | D02 | PSS xu hướng, crash, leak diagnostic |
| S08 | Chụm đổi mật độ 3→5→7→5→3→1→3 (gesture 2 ngón chuẩn hóa) + chuyển tab Library/Album | D02 | jank trong và ngay sau đổi mức, peak PSS, vị trí anchor đúng |
| S09 | Nền 30 giây → trở lại | D02 | PSS mốc, latency, load lại |
| S10 | Xem 10 video ngắn hoặc loop cố định | D05 (nếu F15 hoàn thành) | player lifecycle, CPU, PSS |
| S11 | Search/filter/album lớn | D03 | latency, memory, kết quả đúng |
| S12 | Xóa/khôi phục/chia sẻ (không gửi) | D06 | parity, không benchmark phá dữ liệu |
| S13 | Hero mở → đóng bằng nút back, lặp 30 lần trên 30 ô khác nhau | D02 | frame P95/P99 trong animation, PSS theo vòng lặp, thời gian tới ảnh nét |
| S14 | Mở ảnh → vuốt xuống đóng, lặp 50 lần | D02 | PSS xu hướng (giải phóng ảnh lớn), frame trong cử chỉ, retained bitmap (diagnostic) |
| S15 | Kéo scrubber từ mới nhất tới cũ nhất trong 2 giây rồi ngược lại, lặp 5 lần | D03 | số decode bắt đầu/bị huỷ, frame, peak PSS, thời gian tới viewport đầy đủ sau khi dừng |
| S16 | Nhấn giữ + kéo chọn 300 ảnh có tự cuộn, rồi thoát chọn | D02 | frame P95, CPU, tính đúng tập ID |
| S17 | Vuốt ngang nhanh qua 50 ảnh trong viewer | D02 | frame, peak PSS, số decode lân cận bị bỏ |
| S18 | Kéo filmstrip qua 50 ảnh, dừng, lặp 5 lần | D02 | frame, PSS, cache hit dải/lưới, thời gian tới ảnh nét sau khi dừng |
| S19 | Đổi Năm → Tháng → Tất cả, chạm thẻ đi sâu, lặp 10 lần | D03 | frame, PSS (ảnh đại diện lớn), latency |

Chuẩn hóa gesture: scroll theo tọa độ tương đối của vùng grid hoặc semantic node, duration, hướng và số lần; không dựa vào sleep ngẫu nhiên. Tool xác minh điểm bắt đầu/kết thúc và foreground đúng package. Cuộn theo cùng gesture có thể đi qua số ảnh khác do jank; ghi số item/anchor đi qua khi đo được, bổ sung kịch bản fixed-item traversal để đánh giá cùng lượng công việc.

### 9.2. Kiểm soát biến nhiễu

1. Hai APK cùng commit, cùng cấu hình release-like, cài sẵn, quyền giống nhau, cùng dataset và setting (grid, theme, sort).
2. Dùng điện thoại thật làm nguồn chính; emulator chỉ kiểm thử chức năng/diagnostic. Nếu có thiết bị thứ hai low/mid-tier thì ghi và báo riêng, không gộp khác hardware.
3. Ghi model, OS/build, RAM, CPU/SoC nếu biết, refresh rate, pin, nhiệt độ/thermal status, storage, power mode, brightness, charger state. Giữ ổn định trong một condition; tạm nghỉ khi throttling. Không tắt bảo vệ nhiệt hoặc root.
4. Không chạy đồng thời hai APK; đưa app về trạng thái xác định, force-stop khi cần cold process. Không kill tiến trình hệ thống. Tắt tác vụ ngoài bằng cài đặt hợp lệ nếu cần; không thay đổi cấu hình giữa A/B.
5. Cold process ≠ cold disk cache ≠ cold OS page cache. Định nghĩa:
   - app-cold: process không chạy; app data/ảnh còn.
   - app-disk-cold: xóa đúng cache do app sinh bằng cơ chế test được kiểm chứng, không xóa ảnh gốc; memory fresh.
   - warm-disk: seed đúng workflow, force-stop, mở lại không xóa disk.
   - warm-memory: cùng process, lặp workflow đã xác định.
   OS page cache có thể vẫn ấm; không root/drop caches. Ghi giới hạn, luân phiên thứ tự A/B.
6. Startup dùng StartupMode.COLD/WARM/HOT phù hợp; TTFD cùng milestone nội dung thực sự ready. CompilationMode/Profiles giống nhau, log mọi setup.
7. Pilot 2–3 lượt để chỉnh timing/overhead, không gộp pilot vào final. Main 5–10 lượt hợp lệ/variant/condition (mặc định 7), AB/BA luân phiên hoặc random seed cố định; chạy đủ cả khối. Ghi cả lượt fail; chỉ loại do quy tắc định trước như ADB disconnect hoặc background update có evidence. Không loại outlier chỉ vì xấu.
8. Lượt warm-up riêng cho scenario cần warm-up; không dùng warm-up app-cold sai định nghĩa. Cooldown theo điều kiện thiết bị.
9. Báo cáo main matrix tối thiểu: S01, S03, S04, S05, S07, **S08, S13, S14, S15** trên D02 (S15 trên D03); S01/S03 trên D01 và D03 nếu có dung lượng; S06/D05 để kiểm tra ảnh lớn. S16–S19 và các scenario còn lại chạy smoke hoặc mở rộng. Ablation O1/O2 tối thiểu trên D02; O3/O4/O5/O6 thực hiện nếu thời gian cho phép, nếu thiếu ghi rõ.
10. Freeze protocol trước khi thu số liệu nộp. Nếu thay implementation/config sau đó, rerun condition ảnh hưởng cho cả hai flavor, không trộn commit.

## 10. Chiến lược kiểm thử

### Unit tests

- Media sorting/keyset/paging: duplicate date, missing timestamp, delete giữa page, order parity.
- Image key, target bounds/pixel math, decoder guard, invalidation, cache cap/eviction, state khi cancel và concurrency.
- Disk cache temp/atomic, corrupt read, cap, clear, revocation.
- Album/favorite CRUD, permission state, UI reducer, URI error mapping.
- Benchmark parsers, CSV/JSON unit conversion, missing metric/zero denominator, chart generation, fixture manifest validation.

### Instrumented / UI tests dùng chung cho cả hai variant

- Quyền granted/denied/limited và revoke; empty gallery; media update.
- Lưới đúng item; mở đúng viewer, swipe, zoom, back giữ scroll; photo orientation; video lifecycle; album/search/filter.
- Favorite/multi-select/share intent/trash trên fixture; cancel xác nhận hệ thống; dark mode/font scaling/rotation.
- Rapid scroll + click + resize không hiển thị nhầm ảnh, không crash. Kiểm tra ảnh lớn và không hỗ trợ.
- Tương tác theo INTERACTION_SPEC: chụm đổi mật độ giữ anchor trong viewport (3/5/7 cột); hero mở/đóng về đúng ô kể cả khi đã vuốt sang ảnh khác (lưới cuộn tới ô mới); vuốt xuống dưới ngưỡng thì bật về, trên ngưỡng thì đóng; predictive back huỷ giữa chừng không để trạng thái lỗi; kéo chọn dãy đúng tập ID ở 3/5/7 cột và khi tự cuộn; filmstrip và pager đồng bộ; scrubber dừng đúng tháng.
- Giảm chuyển động: hero thay bằng fade, density đổi ngay, không animation thừa.
- Settings xóa cache không xóa media gốc; album ảo không nhân bản ảnh.

### Kiểm thử release và ổn định

- Cài hai APK song song, kiểm tra package label/version; launch release trên device thật, offline.
- Stress S03/S07, crash logs, heap dump nếu nghi leak; có thể dùng LeakCanary chỉ bản debug, không đưa thư viện vào benchmark release.
- Không đánh giá leak qua việc RAM không tức thì về ban đầu. Kiểm tra retained Activity/listener/player và trend qua nhiều vòng.
- Test accessibility (TalkBack, font size), UI screenshot cùng fixture/light/dark; so cả hai variant, các phần media phải đúng và chất lượng tương đương trong điều kiện render đã hoàn tất.
- Review dependency licenses, manifest permissions, secret scanning, lint, test, reproducible build và không có TODO blocking.

## 11. Roadmap — co giãn theo deadline

Không chạy hàng loạt phase nếu checkpoint trước chưa đạt. Thời lượng là ước lượng ngày làm việc, chưa biết deadline thực tế. Phạm vi giữ nguyên theo mục 2 và 7; nếu deadline buộc phải cắt thì cắt P2 trước, ghi quyết định vào DECISIONS.md. P0 + O1/O2/O4 + ma trận chính là phần lõi.

| Phase | Ngày dự kiến | Công việc và deliverables | Gate |
|---|---:|---|---|
| R — UI/UX Research & Interaction Design | 2–3 (bản đầu đã xong 17/12/2026) | nghiên cứu Apple Photos, Google Photos, Samsung Gallery, Aves, Fossify, Immich; ảnh tham khảo hợp lệ kèm nguồn; UI_UX_RESEARCH, DESIGN_SYSTEM, INTERACTION_SPEC, SCREEN_SPEC; prototype tương tác; chỉnh theo góp ý | **CP-R** |
| 0 — Bootstrap | 1–2 | khảo sát Android/SDK/JDK/Gradle/ADB/Python, thiết bị; `git init`, `.gitignore` (results/, fixtures/, keystore, local config); build 2 flavor skeleton; CLAUDE.md, PROGRESS, DECISIONS; smoke test. Có thể làm song song với góp ý CP-R vì không đụng UI | CP0 |
| 1 — Design system & media | 3–4 | `core/designsystem` (token, motion, component có preview light/dark) theo spec đã duyệt; navigation + thanh nổi; permission flow; MediaStore adapter; S-01, S-02 (3 cột), S-08 cơ bản; mockup độ trung thực cao | CP1 |
| 2 — Baseline hoàn chỉnh | 6–8 | **spike kỹ thuật đầu phase:** hero (`SharedTransitionLayout`) + pager + zoom + vuốt đóng + predictive back trên một màn thử; sau đó F03–F18 theo spec, decoder baseline + guard, video; unit/instrumented tests, raw pilot trace | CP2 |
| 3 — Benchmark foundation | 2–3 | dataset D00–D03/D05/D06; ADB doctor, fixture validation, Macrobenchmark, parser/runner/report smoke; baseline pilot | CP3 |
| 4 — Optimization | 4–6 | O1→O6, từng commit + test + micro/diagnostic benchmark; parity; tối ưu có evidence | CP4 |
| 5 — Polish & regression | 2–3 | UX polish shared, P1 còn thiếu, release smoke, accessibility và permission cases, optional P2 nếu đủ thời gian | CP5 |
| 6 — Final benchmark | 2–3 | freeze source/protocol, chạy main matrix, phân tích ablation, charts, kết luận tradeoff | CP6 |
| 7 — Handover | 1–2 | 2 signed/installable APK, source, tool, docs, báo cáo/slide/demo, rehearsal | CP7 |

### Checklist task có thể giao trực tiếp theo thứ tự

- [x] TR1: nghiên cứu UI/UX 6 ứng dụng, ảnh tham khảo hợp lệ + SOURCES.md (docs/research).
- [x] TR2: DESIGN_SYSTEM, INTERACTION_SPEC, SCREEN_SPEC (docs/design).
- [x] TR3: prototype tương tác HTML (docs/design/prototype/index.html), kiểm tra các cử chỉ chính trên trình duyệt.
- [x] TR4: Hoàng duyệt CP-R (17/12/2026), chốt các điểm mở (mục 3.3).
- [ ] T00: thông tin deadline, API, thiết bị thật, RAM/storage, SDK và yêu cầu môn; xác nhận minSdk 30, naming, repo.
- [ ] T01: `git init`, project, version catalog, CI nếu có, build flavors, package ID, README cách chạy; 2 APK smoke.
- [ ] T02: MediaStore query/permission/content observer, unit tests; fixture script nhỏ.
- [ ] T03: `core/designsystem` theo spec đã duyệt; navigation + thanh nổi; library 3 cột + album + empty/error; mockup độ trung thực cao cho CP1.
- [ ] T04: spike hero/pager/zoom/vuốt đóng/predictive back; baseline image pipeline/decoder/guard (không downsample); viewer hoàn chỉnh.
- [ ] T05: chụm mật độ, Năm/Tháng, scrubber, kéo chọn, filmstrip, info sheet, P1 còn lại, settings, accessibility; parity suite.
- [ ] T06: ADB tool doctor, manifests, install/validate fixtures, không xóa ảnh cá nhân.
- [ ] T07: Macrobenchmark tests + UIAutomator scenarios; parse metrics; pilot baseline + optimized stub.
- [ ] T08: O1 downsampling; test bitmap math/orientation/quality; evidence before/after.
- [ ] T09: O2 memory LRU + single-flight; eviction/cancel/concurrency tests.
- [ ] T10: O3 disk cache; tradeoff, restart/invalidation/privacy tests.
- [ ] T11: O4 paging; parity metadata/page/scroll/refresh.
- [ ] T12: O5 scheduling; fast scroll, stale result, bounded decode/prefetch.
- [ ] T13: O6 lifecycle/adaptive cache; stress/rotation/permission revoke, diagnostic heap.
- [ ] T14: regression all shared features; polish both variants; P2 decision recorded.
- [ ] T15: freeze commit + config; run matrix; publish raw + summary + charts + run provenance.
- [ ] T16: verify/install release APKs from clean setup, handover docs; report/slide outline; rehearsal.

### Checkpoint acceptance

| Gate | Điều kiện để qua |
|---|---|
| CP-R | chủ dự án duyệt nghiên cứu UI/UX, design system, interaction spec, screen spec và prototype; các điểm mở ở mục 3.3 được chốt và ghi DECISIONS.md. Chưa qua CP-R thì không viết UI chính thức |
| CP0 | 2 package build/cài được hoặc xác định blocker thực tế; toolchain documented; chủ dự án xác nhận thời hạn và scope |
| CP1 | design system trong code khớp spec đã duyệt; mockup độ trung thực cao được duyệt; query/quyền/empty/error thật hoạt động |
| CP2 | baseline dùng được end-to-end với bộ P0/P1 đã chốt; safety guard và diagnostics mô tả; tag baseline-reference; duyệt baseline không cố tình tệ |
| CP3 | tool chạy một scenario end-to-end trên thiết bị thật, raw→chart đúng, D02 manifest verified; Hoàng duyệt protocol |
| CP4 | từng O có test, bằng chứng và tradeoff; không giảm parity; kiểm tra quality; cấu hình final quyết định bằng pilot |
| CP5 | cả hai APK hoàn thiện UX, parity pass, installable release-like; không lỗi blocking; scope freeze |
| CP6 | raw logs thật, run IDs/config, repeats, thất bại và giới hạn ghi đầy đủ; bảng biểu kiểm lại bằng source; không dùng synthetic |
| CP7 | Hoàng kiểm tra hai APK trên điện thoại, chạy tool bằng hướng dẫn, demo rehearsal, nhận đủ source/docs/report |

## 12. Tài liệu học thuật và demo

### Báo cáo cuối kỳ — đề cương

1. Giới thiệu: động cơ, mục tiêu, phạm vi Android, câu hỏi nghiên cứu.
2. Cơ sở lý thuyết: RAM/heap/native/graphics/PSS, bitmap decode, GC, CPU/frame budget, cache LRU, paging, concurrency, lifecycle; phân biệt bộ nhớ trong và dung lượng lưu trữ.
3. Kiến trúc hệ thống: sơ đồ UI/domain/media/pipeline; flavor A/B và benchmark tool; data model, quyền và privacy.
4. Baseline và các kỹ thuật tối ưu: pseudocode, công thức, diagram, complexity/đánh đổi, evidence trước/sau; mô tả kỹ thuật đã loại nếu có.
5. Phương pháp thực nghiệm: thiết bị, dataset, profile, A/B, scenario, cache conditions, metric definitions, repetitions, kiểm soát nhiễu, giả thuyết/ngưỡng định trước.
6. Kết quả: bảng thật + provenance, plots + IQR, lỗi, ablation, qualitative UX.
7. Thảo luận: tradeoff cache, độ phân giải và số lượng ảnh, hạn chế thiết bị/OS/dataset, giới hạn kết luận. Không khái quát cho mọi Android hoặc iPhone.
8. Kết luận: mức đạt mục tiêu thực sự, kỹ thuật hữu ích nhất theo evidence, hướng phát triển.
9. Phụ lục: lệnh reproduce, commit/APK hashes, config, link raw results, mô tả test, tài liệu tham khảo và khai báo AI hỗ trợ theo quy định trường.

### Demo 5–8 phút (điều chỉnh theo yêu cầu giảng viên)

- 30s: vì sao gallery là workload bộ nhớ lớn; hai APK chung codebase.
- 1–2 phút: mở app, duyệt library/album, viewer zoom/swipe/search; chứng minh UI và chức năng giống nhau.
- 1 phút: sơ đồ pipeline và khác biệt baseline/optimized, công thức bitmap.
- 1–2 phút: benchmark tool chạy smoke S03 ngắn hoặc scenario đã chuẩn hóa; trình bày run thật đã chuẩn bị trước thay vì chờ full matrix. Nếu không kết nối được điện thoại thì trình chiếu log/clip thật đã ghi.
- 1–2 phút: charts RAM, CPU/frame, cache/ablation; nêu ít nhất một đánh đổi/giới hạn thực nghiệm.
- Kết: phần code của mình, khả năng tái lập, kết luận.

### Artifact bàn giao

```text
submission/
  LumaGallery-baseline-release.apk
  LumaGallery-optimized-release.apk
  SHA256SUMS.txt
  source-link.txt             # repository + commit/tag; hoặc source archive
  benchmark-tool/             # script + requirements + config example
  evidence/                   # actual run summaries, charts, raw data selected
  README-VI.md
  REPORT.*                    # theo template trường
  PRESENTATION.*              # theo template trường
```

Không đưa keystore, token, ảnh cá nhân, log chứa dữ liệu nhạy cảm vào nộp. Các APK phải verify chữ ký/checksum và cài được; lưu signer phù hợp để rebuild. Báo cáo/slide được tạo sau CP6 từ số liệu thật, không viết kết luận giả trước.

## 13. Lệnh phát triển và nghiệm thu dự kiến

Claude kiểm chứng task names bằng Gradle tasks rồi cập nhật README theo project thực tế; đây là minh họa cho Windows.

```powershell
.\gradlew.bat :app:assembleBaselineDebug :app:assembleOptimizedDebug
.\gradlew.bat :app:testBaselineDebugUnitTest :app:testOptimizedDebugUnitTest
.\gradlew.bat :app:lintBaselineDebug :app:lintOptimizedDebug
.\gradlew.bat :app:connectedBaselineDebugAndroidTest
.\gradlew.bat :app:connectedOptimizedDebugAndroidTest
adb devices -l
adb shell dumpsys meminfo -a vn.edu.lumagallery.baseline
adb shell dumpsys meminfo -a vn.edu.lumagallery.optimized
```

- Macrobenchmark configure variant matching theo flavor trước khi viết lệnh cụ thể; test lần lượt từng package. Không ghi lệnh chưa kiểm chứng là chạy thành công.
- Build release/benchmark với cấu hình tương đương theo docs; release signing local ngoài Git. Dùng apksigner verify và sha256sum/Get-FileHash.
- Ghi log ngày/commit, môi trường, test suite pass/fail/unrun, kết quả và blocker.
- CI khi có: unit test/lint/build cả flavor; UI tests và benchmark device chạy riêng. Không dùng CI emulator làm kết quả performance chính.

## 14. Rủi ro và phương án dự phòng

| Rủi ro | Xử lý |
|---|---|
| Deadline ngắn | Giữ core gallery P0, O1/O2/O4, tool và main benchmark; cắt editor, tiles và P1 ít liên quan; chốt lại scope cho cả hai |
| Baseline OOM với ảnh rất lớn | guard theo kích thước/worker, fallback cùng safety policy, ghi event; không cố ý OOM; nếu xảy ra báo failure |
| Không có điện thoại thật | emulator test chức năng, mượn máy test/thiết bị trường; nếu không có, kết luận hạn chế, không tuyên bố native physical results |
| SD/storage thiếu | dataset 1k/5k tùy dung lượng; báo giới hạn; không xóa dữ liệu cá nhân |
| Thermal/CPU dao động | pilot, block A/B, cooldown, record conditions, không vô hiệu cơ chế an toàn |
| Disk cache làm chậm | đo cold/warm và disk usage, có thể không giữ trong final nếu không hiệu quả |
| Permission thay đổi theo OS | tra docs, guard API, test limited/revoked, graceful fallback |
| PSS không giảm ngay | phân tích heap/graphics/cache, quan sát trend, tách measurement và diagnostic; không ép GC lấy số đẹp |
| Không đo được GPU/energy | đánh dấu N/A, không thay bằng số giả; tập trung RAM, CPU, frame, I/O |
| Claude dừng hoặc mất context | cập nhật PROGRESS/DECISIONS sau mỗi task, commit và next action, không phụ thuộc nội dung chat cũ |
| UI phức tạp | dùng component dùng chung, ưu tiên interaction cốt lõi, motion nhẹ, screenshot check cả hai |
| Hero + pager + zoom + vuốt đóng khó ghép trong Compose | spike đầu Phase 2; nếu không ổn định, phương án dự phòng là fade + scale nhẹ, áp dụng cho **cả hai** flavor và ghi DECISIONS.md |
| Chụm đổi mật độ nhảy vị trí | anchor theo ô dưới tâm 2 ngón, UI test tự động ở 3/5/7 cột |
| Không có iPhone/Samsung để đối chiếu cảm giác | thông số trong INTERACTION_SPEC là giá trị tự đặt; chỉnh sau khi thử trên máy Android thật |

## 15. Definition of Done cuối kỳ

- [ ] Hai APK khác application ID, cài song song, cùng commit source, chức năng/UI theo scope đã chốt, không lỗi blocking.
- [ ] Gallery thật đọc media hợp lệ offline, duyệt/mở/zoom/album, thao tác P1 được chốt, permission/lifecycle/empty/error đúng.
- [ ] Mọi tương tác P0/P1 trong INTERACTION_SPEC chạy đúng trên máy thật (chụm mật độ, hero, vuốt đóng, predictive back, filmstrip, scrubber, kéo chọn); giao diện khớp DESIGN_SYSTEM/SCREEN_SPEC đã duyệt ở CP-R; hai flavor cho ảnh chụp màn hình giống nhau (trừ label).
- [ ] Baseline hợp lý, optimized có kỹ thuật thực thi được và giải thích; test parity/quality/ảnh gốc không đổi.
- [ ] Tool benchmark bên ngoài chạy ít nhất một workflow đầy đủ raw→summary→chart; có hướng dẫn Windows dễ tái lập.
- [ ] Main benchmark trên thiết bị thật nếu có, số lần lặp và provenance đầy đủ; không gắn kết quả khi chưa đo; nêu rõ phần chưa đạt.
- [ ] Báo cáo có phương pháp, định nghĩa metrics, kết quả thật, đánh đổi, giới hạn; slide/demo phù hợp template; mọi số liệu truy về run.
- [ ] Source/test/docs/versions/licenses đầy đủ; không secrets hoặc media cá nhân; APK verify và có checksum.
- [ ] Chủ dự án có thể cài app, chạy benchmark smoke, giải thích kỹ thuật chính và tái lập kết quả bằng README.

## 16. Tài liệu kỹ thuật tham chiếu

Claude cần kiểm tra lại tài liệu chính thức tương ứng với phiên bản sdk/dependency đã chọn ở CP0. Các đường dẫn Android Developers chính thức sau là điểm xuất phát đã đối chiếu ngày lập plan:

- Bitmap memory architecture: https://developer.android.com/topic/performance/memory/bitmaps
- Bitmap loading: https://developer.android.com/topic/performance/graphics/load-bitmap
- MediaStore / shared media: https://developer.android.com/training/data-storage/shared/media
- Build variants / product flavors: https://developer.android.com/build/build-variants
- Macrobenchmark setup: https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview
- Macrobenchmark metrics: https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics
- Performance measurement: https://developer.android.com/topic/performance/measuring-performance
- Memory assessment tools: https://developer.android.com/topic/performance/memory/guide/tools-overview
- Shared elements trong Compose: https://developer.android.com/develop/ui/compose/animation/shared-elements
- Predictive back: https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture
- Tài liệu thiết kế của dự án: docs/research/UI_UX_RESEARCH.md (kèm danh sách nguồn về các app tham khảo), docs/design/*.md.
- Các chủ đề cần tra thêm trước khi code: Android 14 partial photo access, PagingSource, Media3 lifecycle, ExifInterface, Android Studio Memory Profiler, Perfetto trace, Compose accessibility, license dependencies.

## 17. Prompt khởi động cho Claude Code

Đặt PLAN.md vào thư mục gốc repository và gửi Claude:

> Đọc toàn bộ PLAN.md, khảo sát repository và môi trường hiện tại. Đây là dự án cuối kỳ môn Tối ưu phần mềm di động, mục tiêu là hai APK Gallery Android hoàn thiện, cùng codebase/UI/chức năng nhưng khác pipeline quản lý bộ nhớ, cùng công cụ benchmark độc lập trên PC. Hãy tuân thủ checkpoints, không tạo baseline cố tình lỗi, không giả dữ liệu. Thiết kế UI/UX nằm ở docs/research và docs/design; không viết UI chính thức khi CP-R chưa được duyệt. Bắt đầu Phase 0: kiểm tra toolchain thật, thiết bị/ADB, thông tin deadline và những giả định còn thiếu; đề xuất cấu hình cụ thể, tạo CLAUDE.md và docs/PROGRESS.md, docs/DECISIONS.md, bootstrap hai flavor chạy được nếu môi trường cho phép. Chạy kiểm tra thực tế, ghi lệnh/kết quả/commit và báo CP0 để tôi duyệt trước Phase 1. Không xây toàn bộ dự án trong một lượt.

Sau mỗi checkpoint, dùng prompt:

> Tôi duyệt CP[n] theo phạm vi đã thống nhất. Đọc lại PLAN.md và docs/PROGRESS.md, tiếp tục phase kế tiếp. Hoàn thành code, tests, evidence, tài liệu và commit. Dừng tại checkpoint kế tiếp hoặc báo blocker thực tế; không tự mở rộng phạm vi hay bịa kết quả.

**Kết thúc kế hoạch.** Những quyết định cần Hoàng xác nhận ở CP-R: hướng thiết kế và các điểm mở ở mục 3.3. Ở CP0: deadline, cấu hình điện thoại thử nghiệm, phạm vi P1/video, yêu cầu bắt buộc của giảng viên, ngôn ngữ UI, tên dự án/package và template báo cáo. Nếu không có yêu cầu khác, dùng đề xuất trong tài liệu và ghi rõ trong DECISIONS.md.
