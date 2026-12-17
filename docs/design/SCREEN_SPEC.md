# Screen Spec: Luma Gallery

> Phiên bản 1.0, 17/12/2026. Trạng thái: **chờ duyệt (CP-R)**.
> Token: [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md). Hành vi: [INTERACTION_SPEC.md](INTERACTION_SPEC.md). Prototype: [prototype/index.html](prototype/index.html).
> Mọi màn hình giống hệt nhau ở Baseline và Optimized. Khác biệt duy nhất được phép: tên launcher ("Luma Baseline" / "Luma Optimized") và dòng phiên bản trong Cài đặt → Giới thiệu.

## Sơ đồ điều hướng

```text
Onboarding ──► Main (FloatingNavBar)
                 ├─ Ảnh (Library) ─────────┬─► Viewer ──► Info sheet
                 │   ├─ Năm / Tháng / Tất cả │      └──► Thêm vào album (sheet)
                 │   └─ Chế độ chọn ─────────┴─► Thêm vào album (sheet), Sharesheet
                 ├─ Bộ sưu tập ──► Album detail ──► Viewer
                 │                 ├─ Tạo album ──► Media picker
                 │                 └─ Gần đây đã xóa ──► Viewer (chế độ thùng rác)
                 └─ Tìm kiếm ──► Kết quả ──► Viewer
               Ảnh ⋮ ──► Cài đặt
```

Mọi đích dùng Navigation Compose (type-safe routes). Viewer là đích riêng, chia sẻ `SharedTransitionLayout` với nguồn.

---

## S-01. Onboarding và quyền

| Phần | Nội dung |
|---|---|
| Bố cục | minh họa vector ở 40% trên, tiêu đề `displayTitle` "Ảnh của bạn, gọn gàng", mô tả 2 dòng "Luma chỉ đọc ảnh trên máy. Không tải lên đâu cả.", nút chính "Cho phép truy cập ảnh" |
| Quyền | API 33+: `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` (+ `READ_MEDIA_VISUAL_USER_SELECTED` API 34+). API 30–32: `READ_EXTERNAL_STORAGE`. Tùy chọn sau: `ACCESS_MEDIA_LOCATION` (hỏi khi mở Info sheet lần đầu có vị trí) |
| Kết quả | Toàn quyền → Main. Giới hạn → Main + banner. Từ chối → màn này đổi nút thành "Mở Cài đặt" và thêm dòng giải thích |
| Nghiệm thu | không crash với từ chối, thu hồi khi app đang chạy, đổi tập ảnh được chọn |

## S-02. Ảnh (Library), chế độ Tất cả

```text
┌──────────────────────────────┐
│ Ảnh                     ⋮    │  ← tiêu đề lớn, thu thành thanh nhỏ khi cuộn
│ 12.480 ảnh · 312 video        │  ← caption
├──────────────────────────────┤
│ Thứ Bảy, 14 thg 12     [Chọn]│  ← SectionHeader (dính)
│ ▢▢▢                          │  ← lưới 3 cột, 2dp
│ ▢▢▢                         ▌│  ← scrubber (khi cuộn)
│ Thứ Sáu, 13 thg 12           │
│ ▢▢▢                          │
│                              │
│ (Năm·Tháng·[Tất cả]) (⬚ ◇ ⌕) │  ← ViewModeSwitcher + FloatingNavBar
└──────────────────────────────┘
```

| Thành phần | Chi tiết |
|---|---|
| Thứ tự | mới nhất ở **trên cùng**. (Apple đặt mới nhất dưới cùng. Luma theo quy ước Android/Google, phù hợp người dùng Android và giúp TTFD đơn giản: trang đầu tiên = mới nhất) |
| Section | theo ngày ở 1 và 3 cột; theo tháng ở 5 và 7 cột |
| Ô | `PhotoTile`. Video có badge thời lượng góc dưới phải. Yêu thích có tim nhỏ góc dưới trái (1 và 3 cột) |
| Menu ⋮ | Chọn · Phóng to lưới · Thu nhỏ lưới · Cài đặt |
| Trạng thái | loading (lưới placeholder), rỗng, từ chối quyền, quyền giới hạn (banner đầu lưới) |
| Nghiệm thu | 10.000 ảnh mở được; vị trí cuộn giữ khi xoay màn hình và khi quay lại từ Viewer; ảnh mới chụp xuất hiện không cần khởi động lại |

## S-03. Ảnh, chế độ Tháng

- Mỗi tháng là một thẻ rộng toàn màn hình trừ lề 16dp, tỉ lệ 4:3, bo 16dp: **1 ảnh lớn + dải 4 ảnh nhỏ** bên dưới. Tiêu đề "Tháng 12, 2026" và "248 ảnh" phủ trên ảnh lớn với gradient scrim dưới.
- Ảnh đại diện: ảnh yêu thích mới nhất của tháng, nếu không có thì ảnh mới nhất. (Không phân tích nội dung ảnh.)
- Chạm thẻ → Tất cả, cuộn tới tháng đó.

## S-04. Ảnh, chế độ Năm

- Lưới 2 cột thẻ vuông bo 16dp. Mỗi thẻ: ảnh đại diện của năm + "2025" (`sectionMonth`) + số ảnh.
- Chạm thẻ → Tháng, cuộn tới năm đó.

## S-05. Chế độ chọn

- Thay tiêu đề bằng `SelectionTopBar`: × · "Đã chọn 12" · "Chọn tất cả".
- Thay `FloatingNavBar` bằng `ActionBar`: Chia sẻ · Thêm vào album · Yêu thích · Xóa. Disabled khi chọn 0.
- Section header hiện "Chọn tất cả" / "Bỏ chọn".
- Nghiệm thu: kéo chọn đúng tập; xoay màn hình giữ lựa chọn; back thoát chế độ chọn trước khi rời màn.

## S-06. Viewer

```text
┌──────────────────────────────┐
│░← 14 thg 12, 2026 · 09:41  ⓘ░│  ← gradient scrim + chrome
│                              │
│         [   ẢNH   ]          │  ← fit, nền đen (dark) / trắng (light khi chrome hiện)
│                              │
│░  ▫▫▫[▣]▫▫▫▫                ░│  ← Filmstrip
│░  ♡      ⇪      ⊕      🗑   ░│  ← thanh hành động
└──────────────────────────────┘
```

| Thành phần | Chi tiết |
|---|---|
| Thanh trên | back · ngày + giờ (2 dòng nhỏ: "14 thg 12, 2026" / "09:41") · thông tin |
| Thanh dưới | yêu thích · chia sẻ · thêm vào album · xóa |
| Chế độ tập trung | chạm một lần: chrome và filmstrip ẩn, nền đen, ẩn system bars (`WindowInsetsControllerCompat`) |
| Video | nút play lớn giữa ảnh; chạm thì phát bằng Media3 tại chỗ; thanh tua thay filmstrip; một player duy nhất, giải phóng khi rời trang |
| Lỗi | ảnh không đọc được: icon + "Không mở được ảnh này" + tên file |
| Nghiệm thu | mở đúng ảnh; vuốt qua lại; zoom/pan/chạm hai lần; vuốt xuống đóng về đúng ô; predictive back; xoay màn hình giữ ảnh và mức zoom về 1× |

## S-07. Info sheet

Danh sách dạng hai cột (nhãn `caption` muted, giá trị `body`):

| Nhóm | Trường |
|---|---|
| Thời gian | ngày chụp, giờ, múi giờ (nếu có) |
| Tệp | tên, định dạng, dung lượng, độ phân giải, megapixel, thư mục |
| Máy ảnh | hãng, model, ống kính, f/, tốc độ, ISO, tiêu cự (nếu có EXIF) |
| Vị trí | tọa độ chữ (nếu có quyền và dữ liệu) |
| Album | các album ảo chứa ảnh này (chip) |

## S-08. Bộ sưu tập

```text
┌──────────────────────────────┐
│ Bộ sưu tập                 ＋ │
│ Ghim                          │
│ [♡ Yêu thích][▶ Video][▣ Ảnh chụp MH][🗑 Đã xóa]  ← cuộn ngang
│ Album của tôi        Xem tất cả│
│ ┌────┐ ┌────┐                 │
│ │    │ │    │                 │
│ └────┘ └────┘                 │
│ Du lịch Đà Lạt   Gia đình     │
│ 124              56           │
│ Trên thiết bị        Xem tất cả│
│ ┌────┐ ┌────┐                 │
│ Camera 8.210  Download 312    │
└──────────────────────────────┘
```

- "＋" tạo album: dialog nhập tên → Media picker trong app (lưới giống Library, chế độ chọn bật sẵn).
- Nhấn giữ thẻ album của tôi: menu Đổi tên · Xóa album (xác nhận: "Ảnh vẫn còn trong thư viện").
- Mỗi mục hiện tối đa 4 thẻ (2 hàng × 2), "Xem tất cả" mở danh sách đầy đủ.
- Nghiệm thu: số lượng đúng; album rỗng có thẻ icon; xóa album không xóa ảnh.

## S-09. Album detail

- Thanh trên: back · tên album · ⋮ (Chọn, Đổi tên, Xóa album cho album ảo; Chọn cho bucket).
- Thông tin: số ảnh, khoảng thời gian ("Thg 3 – Thg 6, 2025").
- Lưới giống Library (cùng component, cùng chụm mật độ, không có Năm/Tháng).
- Album ảo trống: `EmptyState` + nút "Thêm ảnh".
- **Gần đây đã xóa:** dòng giải thích "Ảnh bị xóa vĩnh viễn sau 30 ngày (do hệ thống quản lý)". Mỗi ô hiện số ngày còn lại. Hành động: Khôi phục · Xóa vĩnh viễn.

## S-10. Tìm kiếm

- Ô tìm kiếm ở trên, tự focus khi vào tab.
- Khi rỗng: các chip gợi ý: Video · Ảnh chụp màn hình · Yêu thích · Năm nay · Tháng trước, và danh sách album.
- Khi gõ (debounce 250ms): kết quả nhóm "Album" (danh sách) và "Ảnh" (lưới theo ngày). Khớp theo tên file, tên album/thư mục, tháng/năm dạng chữ ("tháng 3", "2025", "thg 3 2025").
- Chip bộ lọc loại media có ×.
- Không có kết quả: `EmptyState` nhỏ "Không tìm thấy 'abc'".
- Không có tìm kiếm theo nội dung ảnh (không AI).

## S-11. Cài đặt

| Mục | Nội dung |
|---|---|
| Giao diện | Theo hệ thống / Sáng / Tối |
| Chuyển động | Giảm chuyển động (bật/tắt) |
| Lưới | Mật độ mặc định (3/5/7) |
| Bộ nhớ đệm | "Bộ nhớ đệm hình thu nhỏ: 42,3 MB" · nút "Xóa bộ nhớ đệm" (không xóa ảnh) |
| Quyền | trạng thái quyền hiện tại, nút quản lý |
| Giới thiệu | tên app, phiên bản, flavor, giấy phép mã nguồn mở |

Không hiển thị số liệu benchmark hay RAM trong app (đo bằng công cụ ngoài, xem PLAN mục 7).

## S-12. Sheet "Thêm vào album"

- Danh sách album của tôi (ảnh bìa nhỏ 40dp + tên + số lượng) + dòng đầu "＋ Album mới".
- Chạm → thêm, snackbar "Đã thêm 12 ảnh vào 'Du lịch Đà Lạt'".

---

## Ma trận nghiệm thu UI (dùng ở CP1, CP5)

| Kiểm tra | Light | Dark | Font 200% | Ngang | TalkBack |
|---|---|---|---|---|---|
| S-01 → S-12 hiển thị đúng | ☐ | ☐ | ☐ | ☐ | ☐ |
| Không chữ bị cắt, không chồng system bar | ☐ | ☐ | ☐ | ☐ | — |
| Vùng chạm ≥ 48dp | ☐ | — | — | — | ☐ |
| Baseline và Optimized cùng ảnh chụp màn hình (trừ label) | ☐ | ☐ | — | — | — |
