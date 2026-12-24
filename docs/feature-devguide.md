# Khôn — Feature Development Guide

Bản 0.5 · Kiến trúc đã được chủ dự án duyệt. Xem [cây package](coding-convention.md) và [kế hoạch Ghi Thu/Chi](ghi-thu-chi-plan.md) cho ví dụ dùng MVI, Room và Hilt.

Xem [kiến trúc Android trong project](architecture.md) để tra Clean Architecture, SOLID, MVI + UDF, Repository/UseCase, Room/Flow, DataStore, Animation, Bottom Navigation và Deep Link.

## 1. Kiến trúc đã duyệt và công nghệ cần thử

| Nhóm | Phương án | Mức độ hiện tại |
|---|---|---|
| Android | Kotlin, Compose, Material 3, một module `:app`, Gradle Wrapper và version catalog | Đã có trong project mẫu. |
| Luồng giao diện | Compose, `MviViewModel<State, Intent, Effect>`, Coroutines/Flow, MVI + UDF | Screen gửi Intent. ViewModel cập nhật State và phát Effect. Route thu cả hai theo vòng đời và xử lý Effect. |
| Điều hướng và chuyển động | Jetpack Navigation với route nội bộ có kiểu, Bottom Navigation theo Figma, Compose Animation | Đã chốt hướng. Phiên bản Navigation xác nhận ở mốc dựng khung. Phase 1 chưa có Deep Link công khai. |
| Lưu trữ local | Room cho sổ, khoản chờ và các quan hệ dữ liệu. DataStore Preferences cho theme, ẩn số và tùy chọn thiết bị | Đã chốt Room + Flow và DataStore Preferences. Giữ schema và chuẩn bị kiểm thử migration khi có thay đổi schema. |
| Cấp dependency | Hilt và constructor injection | Đã chốt khi triển khai F04. Cấp Room và repository ở phạm vi ứng dụng, tạo ViewModel theo đích điều hướng. |
| QR và liên kết ngân hàng | CameraX, ML Kit bản bundled, Photo Picker, parser VietQR local và adapter Intent | Hướng thử DEV-03/04. Khóa lựa chọn theo offline, ảnh/camera và kết quả A/B/C. Chưa chọn bộ tạo QR nhận tiền. |
| Quyền, widget và tệp | NotificationListenerService, Jetpack Glance và Storage Access Framework theo phạm vi từng mốc | Phương án Bước 4. Cần thử mẫu, quyền, widget và tệp trên thiết bị, nhất là bảo vệ tệp sao lưu. |
| Toolchain và thiết bị | Build mẫu hiện có minSdk 24, compile/target 37, Gradle 9.6, JDK 25 cho daemon | Đây là cấu hình đã build, không phải cam kết hỗ trợ. Bước 4 dùng API 26 làm giả định thử. Chốt minSdk sau kiểm tra thư viện và thiết bị. A23 đã thử màn mẫu, cần thêm nhiều API/hãng ở các mốc sau. |
| Backend, đồng bộ và AI | Phase 1 lưu local. Backend và auth chọn ở Phase 2, nhà cung cấp AI chọn ở Phase 3 | Còn mở theo từng Phase. Giữ ranh giới dữ liệu và ID ổn định từ Phase 1. |

Mô hình đã chốt là **`feature`, `domain`, `data` và `core` ngang cấp trong một module**, theo hướng Presentation → Domain ← Data. Đặt `XxxRepository` trong Domain, `XxxRepositoryImpl` trong Data và binding Hilt trong Core. [Kiến trúc chi tiết](architecture.md) · [Ma trận quyết định nghiệp vụ](../../docs/architecture/DECISION_REVIEW.md).

## 2. Chu trình của một tính năng

| Bước | Chủ dự án và AI cùng làm | Đầu ra |
|---|---|---|
| 1. Chốt đầu vào | Xác định mã F/URD, frame Figma, mục tiêu và ca nghiệm thu. Đối chiếu yêu cầu đã duyệt với nhánh còn mở. | Phạm vi ngắn gọn, đường đi khi lỗi, quyết định chờ chủ dự án nếu có. |
| 2. Vẽ đường dữ liệu | Viết Contract State/Intent/Effect, xác định UseCase hoặc interface repository và nguồn dữ liệu. Chọn đường khôi phục state và dữ liệu. | Bốn tệp màn, package component và thay đổi ở Domain/Data nếu có. |
| 3. Tách một luồng chạy được | Nối Screen → Intent → ViewModel → Domain/Data. Trả kết quả về State hoặc Effect để Route xử lý. Nối trạng thái rỗng, lỗi và phục hồi theo rủi ro. | Diff nhỏ có thể review và bản cài cho ca chính khi đổi code. |
| 4. Kiểm chứng | Build/lint/test phù hợp. Chủ dự án cài build và tự chạy ca nghiệm thu với dữ liệu mẫu. Khi cần, AI giải thích state đi qua các lớp và đọc log lỗi đã che dữ liệu. | Lệnh và kết quả, mã máy/build, ca còn chờ. |
| 5. Review và đóng việc | So với URD, Figma, mã cũ và checklist. Review diff theo Git Flow khi repo sẵn sàng. Cập nhật tài liệu nếu có quyết định thay đổi. | Thay đổi đã review, bản demo và tiêu chí đánh dấu xong. |

Khi review MVI, dựng Screen bằng state mẫu, kiểm tra Intent tạo đúng State và chỉ phát Effect ở nhánh cần thiết. Thử tái tạo màn, quay lại từ hệ thống và thao tác lặp để kiểm tra Route tiêu thụ Effect đúng vòng đời và sổ vẫn nhất quán.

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

### F11 · Lịch sử và header Trang chủ

- Lịch sử đọc các khoản đang có hiệu lực từ Room, nhóm theo ngày nghiệp vụ và giữ thứ tự từ mới đến cũ. Tìm ghi chú không phân biệt hoa thường và dấu. Truy vấn tiền như `50000` hoặc `50.000đ` khớp chính xác số VND sau chuẩn hoá. Lọc theo loại, khoảng ngày và danh mục. Tổng chi theo ngày được tính từ kết quả đang hiển thị.
- Xem chi tiết bằng ID. Sửa giữ ID và nguồn ghi của khoản, kiểm tra phiên bản bản ghi để tránh ghi đè một thay đổi mới hơn. Xoá dùng dấu xoá mềm. Hoàn tác chỉ khôi phục đúng lượt xoá. Header Trang chủ dùng logo Khôn và ngày đầy đủ theo Figma mới. [Lịch sử](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=16-593) · [Trang chủ](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=15-617).
- Trên nhánh `feature/f11-history`, Gradle build APK thành công, 8/8 unit test đạt và lint có 0 lỗi, 31 cảnh báo. Room schema v1 giữ nguyên SHA-256. Trên Samsung A23 Android 14, AndroidJUnitRunner đạt 13/13, gồm kiểm thử tìm theo ghi chú và tiền, lọc tháng, sửa, xoá và hoàn tác bằng khoản mẫu. Chạy lại riêng ca Lịch sử với kiểm tra logo và ngày đầy đủ ở header Trang chủ cũng đạt.

## 4. Nội dung còn mở trước mốc tương ứng

1. Duyệt quy trình Git và vị trí repo trước khi khởi tạo theo [Git Flow](git-flow.md).
2. Xác nhận minSdk, phiên bản Navigation và các tích hợp QR/thông báo tại mốc thử tương ứng.
3. Xác nhận định dạng tệp sao lưu trước khi làm phần phục hồi.

Ghi các lựa chọn kỹ thuật bổ sung trong [kiến trúc của Khon](architecture.md). Khi có yêu cầu triển khai, bắt đầu nền Room ở DEV-07 theo phạm vi việc đã giao. Nhà cung cấp hoặc tích hợp cần được khóa ở phase tương ứng sau khi có bằng chứng thử.

[Coding Convention](coding-convention.md) · [Kế hoạch Bước 6](../../docs/06-build-app/DEVELOPMENT_PLAN.md) · [Backlog](../../FEATURE_BACKLOG.md)
