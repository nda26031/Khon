---
name: khon-architecture
description: Design or review Khôn Android Clean Architecture, including MVI contracts and ViewModels, package boundaries, Hilt, typed routes, local storage, ledger invariants, schema changes, and backup restore.
---

# Kiến trúc Android của Khôn

Dùng [kiến trúc Android đã duyệt](../../../docs/architecture.md) và [quy ước mã nguồn](../../../docs/coding-convention.md). Khi workspace đầy đủ, tra [mô hình dữ liệu](../../../../docs/architecture/DATA_MODEL.md) và [ma trận quyết định](../../../../docs/architecture/DECISION_REVIEW.md). Giữ trạng thái đã duyệt, cần thử hoặc chưa chốt theo tài liệu.

- Giữ một module `:app` với `feature`, `domain`, `data` và `core` ngang cấp. Chiều phụ thuộc Presentation → Domain ← Data. Dùng `domain.<nghiệp-vụ>.model/repository/usecase` và `data.<nghiệp-vụ>.datasource/mapper/repository`. Tên interface là `XxxRepository`, lớp triển khai tương ứng là `XxxRepositoryImpl`. Hilt lắp ghép ở `core.di`. Đặt nguồn riêng dưới Data và UI dùng chung trong `core.ui`.
- Dùng `feature.<name>.presentation` cho mỗi feature. Mỗi màn có `XxxContract.kt`, `XxxViewModel.kt`, `XxxRoute.kt`, `XxxScreen.kt` và package `component` cho UI riêng. Dùng `XxxState` bất biến cùng `XxxIntent` và `XxxEffect` kiểu sealed. Cấu trúc nhiều màn và cách đặt tên nằm trong [Coding Convention](../../../docs/coding-convention.md).
- ViewModel kế thừa `core.presentation.mvi.MviViewModel<State, Intent, Effect>`, nhận `onIntent`, bảo vệ cập nhật State qua `setState` và phát Effect qua `sendEffect`. Route thu State theo vòng đời và là collector Effect duy nhất của màn. Dùng State hoặc nguồn dữ liệu bền vững cho kết quả cần phục hồi, dùng Effect cho thao tác UI tức thời. UseCase xử lý nghiệp vụ nhiều bước hoặc dùng chung.
- Room + Flow là nguồn sổ. DataStore Preferences giữ tuỳ chọn thiết bị. Phase 1 hoạt động local, tài khoản và đồng bộ thuộc Phase 2. Route nội bộ có kiểu, chỉ truyền ID hoặc tham số nhỏ. Dữ liệu cần sống qua đóng tiến trình lưu tại nguồn bền vững.
- Giữ số tiền VND nguyên, ID ổn định, lịch sử và dữ liệu cũ qua migration. Lịch sử tìm theo ghi chú hoặc số tiền. Báo cáo chỉ cộng khoản đã ghi sổ. Xác nhận lặp một khoản chờ chỉ ghi một lần.
- Phục hồi theo thứ tự kiểm tra tệp → xem trước → xác nhận → sao lưu sổ hiện tại → thay sổ. Lỗi hoặc huỷ giữ sổ hiện tại.
