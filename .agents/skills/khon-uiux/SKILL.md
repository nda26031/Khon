---
name: khon-uiux
description: Design, implement, or review Khôn Android screens and shared Compose UI, including Figma handoff, theme, tokens, typography, AppShell, and navigation behavior.
---

# UI/UX của Khôn

Đọc [AGENTS.md](../../../AGENTS.md). Với UI đang triển khai, đối chiếu [hệ thiết kế](../../../../docs/uiux/DESIGN_SYSTEM.md) và [danh sách frame Figma](../../../../docs/uiux/SCREEN_INVENTORY.md) khi workspace đầy đủ có sẵn. Nếu thiếu nguồn liên quan, nêu rõ phần thiết kế còn cần xác minh.

- Dựng `XxxScreen` từ State và gửi Intent qua callback. Dùng package `component` cho UI riêng của màn, `core.ui.component` cho UI dùng chung và `core.ui.theme` cho token. `XxxRoute` thu State/Effect theo vòng đời, chạy điều hướng và gọi API hệ thống. Preview gọi Screen trực tiếp với state mẫu. [Quy ước cấu trúc màn](../../../docs/coding-convention.md).
- Giữ phong cách fintech xanh ngọc, Sáng/Tối/Theo hệ thống và chữ Be Vietnam Pro. Dùng token từ theme chung và kiểm tra trạng thái sáng, tối, chữ lớn và màn hẹp theo phạm vi thay đổi.
- Giữ bố cục Trang chủ gồm tổng quan, Thu/Chi, ba shortcut và Gần đây. Menu icon-only có Trang chủ, Báo cáo, Lịch sử, Cài đặt và nút Quét lõm giữa. Quét là hành động mở màn, Back quay về tab đã mở. Khi đổi tab, giữ trạng thái màn như bộ lọc và vị trí cuộn.
- Mọi màn có nội dung chính cách mép vùng an toàn `16.dp` mỗi bên. Phần tử đầu tiên, kể cả tiêu đề hoặc thanh công cụ, bắt đầu `12.dp` dưới cạnh dưới thanh trạng thái. Nền có thể phủ tới mép thiết bị. Quy tắc áp dụng khi thiết kế, triển khai và review UI.
- `AppShell` áp dụng và tiêu thụ inset từ `Scaffold` trước khi thêm khoảng cách chung cho `NavHost`. Màn con dùng trực tiếp khoảng cách này và tránh áp lại inset thanh trạng thái hay padding chung. Menu dưới nằm ngoài padding nội dung.
- Đối chiếu các biến thể, trạng thái và kích thước của component với frame tương ứng. Thành phần dùng chung nhận dữ liệu và callback. Dùng nhãn trợ năng cho nút chỉ có icon và vùng chạm mục tiêu `48.dp`.
