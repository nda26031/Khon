---
name: khon-architecture
description: Design or review Khôn Android architecture, including feature boundaries, MVVM and UDF, dependency injection, typed routes, local storage, ledger invariants, schema changes, and backup restore.
---

# Kiến trúc Android của Khôn

Dùng [kiến trúc Android đã duyệt](../../../docs/architecture.md) và [quy ước mã nguồn](../../../docs/coding-convention.md). Khi workspace đầy đủ, tra [mô hình dữ liệu](../../../../docs/architecture/DATA_MODEL.md) và [ma trận quyết định](../../../../docs/architecture/DECISION_REVIEW.md). Giữ trạng thái đã duyệt, cần thử hoặc chưa chốt theo tài liệu.

- Một module `:app`, package theo tính năng, constructor injection qua application container. Compose gửi hành động, ViewModel công bố `StateFlow<UiState>` chỉ đọc, Repository quản lý truy cập dữ liệu. Dùng UseCase khi quy tắc nhiều bước hoặc nhiều nơi dùng chung.
- Room + Flow là nguồn sổ. DataStore Preferences giữ tuỳ chọn thiết bị. Phase 1 hoạt động local, tài khoản và đồng bộ thuộc Phase 2. Route nội bộ có kiểu, chỉ truyền ID hoặc tham số nhỏ. Dữ liệu cần sống qua đóng tiến trình lưu tại nguồn bền vững.
- Giữ số tiền VND nguyên, ID ổn định, lịch sử và dữ liệu cũ qua migration. Lịch sử tìm theo ghi chú hoặc số tiền. Báo cáo chỉ cộng khoản đã ghi sổ. Xác nhận lặp một khoản chờ chỉ ghi một lần.
- Phục hồi theo thứ tự kiểm tra tệp → xem trước → xác nhận → sao lưu sổ hiện tại → thay sổ. Lỗi hoặc huỷ giữ sổ hiện tại.
