# UX

Thiết kế đầy đủ nằm ở: [research/UI_UX_RESEARCH.md](research/UI_UX_RESEARCH.md), [design/DESIGN_SYSTEM.md](design/DESIGN_SYSTEM.md),
[design/INTERACTION_SPEC.md](design/INTERACTION_SPEC.md), [design/SCREEN_SPEC.md](design/SCREEN_SPEC.md), prototype [design/prototype/index.html](design/prototype/index.html).

## Khác biệt giữa bản triển khai Compose và spec/prototype (đã ghi để không gây hiểu nhầm)
- Hero và vuốt-đóng tự animate theo bounds ô (không dùng `SharedTransitionLayout`), D-006.
- Cử chỉ chụm trong Compose chỉ đổi mức cột 1/3/5/7; từ 7 cột chụm tiếp thì chuyển sang chế độ Tháng. Từ Tháng/Năm quay lại Tất cả dùng bộ chọn Năm · Tháng · Tất cả (chưa chụm ngược).
- Chọn ảnh đại diện Tháng/Năm: yêu thích mới nhất trong nhóm, nếu không có thì ảnh mới nhất, đúng SCREEN_SPEC.
- Chưa làm (P2): khay xem nhanh ảnh đã chọn (F20), lưới mosaic (F21), tùy biến Bộ sưu tập (F22), chỉnh sửa ảnh (F23), tile theo vùng (F19/O7).
- Tìm kiếm tháng không có năm ("tháng 3") quét mọi năm từ 2000 tới nay bằng điều kiện OR.
- Chưa kiểm chứng trên thiết bị: mọi cử chỉ, animation, haptic, hành vi quyền, giao diện sáng/tối trên máy thật.

## Giới hạn đã biết
- Ảnh thiếu `datetaken` bị xếp cuối danh sách (sắp xếp theo `datetaken DESC, _id DESC` do MediaProvider không cho hàm trong ORDER BY).
- Tên launcher hai bản khác nhau ("Luma Baseline"/"Luma Optimized") và dòng phiên bản trong Cài đặt; mọi thứ còn lại giống nhau.
