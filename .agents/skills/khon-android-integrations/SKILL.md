---
name: khon-android-integrations
description: Implement or review Khôn integrations with Android camera, QR, bank app intents, notification access, and widget entry points. Use for real-device compatibility and integration fallback decisions.
---

# Tích hợp Android của Khôn

Đọc [kiến trúc Android](../../../docs/architecture.md). Khi workspace đầy đủ, tra [ma trận tích hợp](../../../../docs/discovery/INTEGRATION_MATRIX.md) và [ca kiểm chứng kỹ thuật](../../../../docs/architecture/TECHNICAL_VALIDATION.md).

- Thử riêng khả năng đọc QR, mở app ngân hàng, tự điền từng trường và nhận thông báo. Ghi chính xác app, phiên bản, Android và kết quả. Danh sách app mục tiêu là phạm vi kiểm thử.
- Khôn lưu khoản chờ trước khi mở app ngân hàng. Quay lại vẫn cần người dùng xác nhận để ghi sổ. Khi thiếu app hoặc tự điền thất bại, dùng fallback đã đặc tả cho mức A/B/C. Dừng ca thử ở màn kiểm tra thông tin thanh toán.
- Kiểm thử quyền bị từ chối, mất mạng, dữ liệu thiếu và tiến trình bị đóng theo chức năng đang làm. Quyền đọc thông báo là tuỳ chọn. Dùng dữ liệu giả hoặc ẩn danh và tránh đưa số tài khoản thật, OTP hay nội dung thông báo vào log, kho mã và Drive.
- Phase 1 dùng route nội bộ có kiểu. Widget mở màn qua điểm vào nội bộ. Mở ngân hàng đi qua adapter và được kiểm tra độc lập theo app.
