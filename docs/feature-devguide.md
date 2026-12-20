# Khôn — Feature Development Guide

Bản 0.2 · Kiến trúc đã được chủ dự án duyệt. Project Kotlin/Compose đã build được và chủ dự án đã chạy màn mẫu trên A23. Việc triển khai tính năng đang chờ yêu cầu tiếp theo.

Xem [kiến trúc Android trong project](architecture.md) để tra quyết định đã duyệt về SOLID, MVVM + UDF, Repository/UseCase, Room/Flow, DataStore, Animation, Bottom Navigation và Deep Link.

## 1. Kiến trúc đã duyệt và công nghệ cần thử

| Nhóm | Phương án | Mức độ hiện tại |
|---|---|---|
| Android | Kotlin, Compose, Material 3, một module `:app`, Gradle Wrapper và version catalog | Đã có trong project mẫu. |
| Luồng giao diện | Compose, ViewModel, Coroutines/Flow, MVVM + UDF | Đã chốt. ViewModel theo màn, Repository cho dữ liệu, UseCase cho quy tắc nhiều bước hoặc dùng chung. |
| Điều hướng và chuyển động | Jetpack Navigation với route nội bộ có kiểu, Bottom Navigation theo Figma, Compose Animation | Đã chốt hướng. Phiên bản Navigation xác nhận ở mốc dựng khung. Phase 1 chưa có Deep Link công khai. |
| Lưu trữ local | Room cho sổ, khoản chờ và các quan hệ dữ liệu. DataStore Preferences cho theme, ẩn số và tùy chọn thiết bị | Đã chốt Room + Flow và DataStore Preferences. Giữ schema và chuẩn bị kiểm thử migration khi có thay đổi schema. |
| Cấp dependency | Application container và constructor injection | Đã chốt cho Phase 1. Đánh giá DI framework khi độ phức tạp thực tế cần đến. |
| QR và liên kết ngân hàng | CameraX, ML Kit bản bundled, Photo Picker, parser VietQR local và adapter Intent | Hướng thử DEV-03/04. Khóa lựa chọn theo offline, ảnh/camera và kết quả A/B/C. Chưa chọn bộ tạo QR nhận tiền. |
| Quyền, widget và tệp | NotificationListenerService, Jetpack Glance và Storage Access Framework theo phạm vi từng mốc | Phương án Bước 4. Cần thử mẫu, quyền, widget và tệp trên thiết bị, nhất là bảo vệ tệp sao lưu. |
| Toolchain và thiết bị | Build mẫu hiện có minSdk 24, compile/target 37, Gradle 9.6, JDK 25 cho daemon | Đây là cấu hình đã build, không phải cam kết hỗ trợ. Bước 4 dùng API 26 làm giả định thử. Chốt minSdk sau kiểm tra thư viện và thiết bị. A23 đã thử màn mẫu, cần thêm nhiều API/hãng ở các mốc sau. |
| Backend, đồng bộ và AI | Phase 1 lưu local. Backend và auth chọn ở Phase 2, nhà cung cấp AI chọn ở Phase 3 | Còn mở theo từng Phase. Giữ ranh giới dữ liệu và ID ổn định từ Phase 1. |

Mô hình đã chốt là **chia theo chức năng, phân lớp UI–nghiệp vụ–dữ liệu ngay trong một module**, với adapter riêng cho tích hợp Android. [Kiến trúc chi tiết](../../docs/architecture/ARCHITECTURE.md) · [Ma trận quyết định](../../docs/architecture/DECISION_REVIEW.md).

## 2. Chu trình của một tính năng

| Bước | Chủ dự án và AI cùng làm | Đầu ra |
|---|---|---|
| 1. Chốt đầu vào | Xác định mã F/URD, frame Figma, mục tiêu và ca nghiệm thu. Đối chiếu yêu cầu đã duyệt với nhánh còn mở. | Phạm vi ngắn gọn, đường đi khi lỗi, quyết định chờ chủ dự án nếu có. |
| 2. Vẽ đường dữ liệu | Chọn state màn, hành động, lớp xử lý, nguồn dữ liệu và thay đổi schema/quyền nếu có. Tìm mã sẵn có để dùng chung. | Danh sách tệp dự kiến và ảnh hưởng đến dữ liệu hiện tại/offline. |
| 3. Tách một luồng chạy được | Đi từ giao diện đến nguồn dữ liệu và phản hồi người dùng cho một luồng nhỏ. Nối tiếp các trạng thái rỗng, lỗi và phục hồi theo rủi ro. | Diff nhỏ có thể review và bản cài cho ca chính khi đổi code. |
| 4. Kiểm chứng | Build/lint/test phù hợp. Chủ dự án cài build và tự chạy ca nghiệm thu với dữ liệu mẫu. Khi cần, AI giải thích state đi qua các lớp và đọc log lỗi đã che dữ liệu. | Lệnh và kết quả, mã máy/build, ca còn chờ. |
| 5. Review và đóng việc | So với URD, Figma, mã cũ và checklist. Review diff theo Git Flow khi repo sẵn sàng. Cập nhật tài liệu nếu có quyết định thay đổi. | Thay đổi đã review, bản demo và tiêu chí đánh dấu xong. |

## 3. Mẫu ghi một hạng mục

```text
Mã / Phase:
Mục tiêu người dùng:
Nguồn URD / Figma:
Luồng chính và trường hợp lỗi:
Thay đổi state, dữ liệu hoặc quyền:
Tiêu chí đạt:
Cách tự chạy thử:
Kết quả đã xác minh / việc còn mở:
```

Ví dụ F04 · Ghi Thu/Chi. Dùng khung màn 06/07 và dữ liệu mẫu; UI gửi Lưu tới ViewModel; repository ghi đúng một khoản cho mỗi ID thao tác. Ca thử: ghi chi 50.000đ khi offline, chạm Lưu lặp, mở lại app. Khoản vẫn giữ và chỉ xuất hiện một lần. Chạy ca giá trị 0 và lỗi lưu để kiểm UI có phản hồi phù hợp. Ví dụ minh hoạ cách nghiệm thu, chưa phải kết quả triển khai.

## 4. Nội dung còn mở trước mốc tương ứng

1. Duyệt quy trình Git và vị trí repo trước khi khởi tạo theo [Git Flow](git-flow.md).
2. Xác nhận minSdk, phiên bản Navigation và các tích hợp QR/thông báo tại mốc thử tương ứng.
3. Xác nhận định dạng tệp sao lưu trước khi làm phần phục hồi.

Ghi các lựa chọn kỹ thuật bổ sung trong [kiến trúc của Khon](architecture.md). Khi có yêu cầu triển khai, bắt đầu nền Room ở DEV-07 theo phạm vi việc đã giao. Nhà cung cấp hoặc tích hợp cần được khóa ở phase tương ứng sau khi có bằng chứng thử.

[Coding Convention](coding-convention.md) · [Kế hoạch Bước 6](../../docs/06-build-app/DEVELOPMENT_PLAN.md) · [Backlog](../../FEATURE_BACKLOG.md)
