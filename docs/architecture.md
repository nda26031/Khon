# Khôn — Kiến trúc Android và lựa chọn công nghệ

Bản 1.0 · **Kiến trúc đã được chủ dự án duyệt**. Đây là nguồn quyết định kỹ thuật trong `Khon/`. AppShell đã có theme Khôn và điều hướng cơ bản. Các đích hiện hiển thị màn tạm để kiểm tra luồng điều hướng. [Kiến trúc Bước 4](../../docs/architecture/ARCHITECTURE.md) · [Mô hình sổ](../../docs/architecture/DATA_MODEL.md).

## 1. Kiến trúc đã chốt

| Quyết định | Áp dụng trong Khôn |
|---|---|
| SOLID | Tách trách nhiệm theo khả năng thay đổi. Ví dụ bộ đọc ảnh tìm mã QR, bộ phân tích VietQR đọc nội dung mã, adapter ngân hàng mở app. Dùng constructor injection và interface tại ranh giới cần thay thế hoặc kiểm thử. |
| MVVM + UDF | Compose gửi hành động đến ViewModel. ViewModel công bố `StateFlow<UiState>` chỉ đọc, UI thu theo vòng đời. Mượn cách nghĩ Action → State từ MVI; dùng hàm ViewModel trực tiếp cho màn đơn giản và nhóm Action khi màn có nhiều nhánh. |
| Repository + UseCase | Repository là nơi UI hoặc UseCase đọc/ghi dữ liệu nghiệp vụ. Dùng UseCase khi thao tác có quy tắc nhiều bước, phối hợp dữ liệu hoặc được dùng ở nhiều màn. Ví dụ xác nhận khoản chờ và tính báo cáo theo kỳ. Truy vấn đơn giản dùng Repository trực tiếp. |
| Room Database + Flow | Room là nguồn sổ trên máy. Truy vấn theo dõi dùng `Flow`, lệnh ghi dùng `suspend`. Các thay đổi liên quan cùng một giao dịch khi cần. Room phát trạng thái sau commit để Lịch sử và Báo cáo đọc cùng dữ liệu. Export schema và kiểm tra migration. |
| DataStore Preferences | Giữ Sáng/Tối/Theo máy, ẩn số và các tùy chọn nhỏ theo thiết bị. Giao dịch, khoản chờ và dữ liệu nghiệp vụ của sổ nằm trong Room. Quyền camera/thông báo đọc từ trạng thái hệ điều hành. |
| Animation | Dùng API Compose sẵn có cho hiện/ẩn trạng thái, phản hồi lưu, dấu chỉ tab và chuyển màn khi có ích. Hoàn tất nghiệp vụ độc lập với animation. Kiểm cả trường hợp người dùng giảm hoặc tắt chuyển động. |
| Bottom Navigation | Giữ thiết kế icon-only và nút quét ở giữa. Trang chủ, Lịch sử, Báo cáo, Cài đặt là các điểm đến. Quét là hành động mở màn, bấm Back quay lại nơi vừa mở. Kiểm việc giữ bộ lọc và vị trí cuộn khi đổi tab. |
| Deep Link | **Phase 1 chưa triển khai Deep Link công khai vào Khôn.** Dùng route nội bộ có kiểu. Điểm vào từ widget và việc mở app ngân hàng xử lý riêng theo mục 3. |

Luồng mẫu: **Bấm xác nhận khoản chờ → ViewModel → ConfirmPendingTransactionUseCase → Repository → Room commit → Flow → UI cập nhật**. Ràng buộc chống ghi lặp nằm ở tầng dữ liệu. Tab, animation và thao tác quay lại không tự xác nhận giao dịch.

Tài liệu nền: [Android Architecture Recommendations](https://developer.android.com/topic/architecture/recommendations), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [Compose Animation](https://developer.android.com/develop/ui/compose/animation/quick-guide), [Jetpack Navigation](https://developer.android.com/guide/navigation).

## 2. Cấu trúc và quy ước kỹ thuật

| Quy ước | Cách áp dụng |
|---|---|
| Một Activity và một Gradle module, chia package theo chức năng | Dùng từ đầu để mỗi thay đổi đơn giản và dễ review. Nhóm `feature`, `ledger`, `storage` và `integration` theo [Coding Convention](coding-convention.md). Tách Gradle module khi cần giảm tác động build hoặc khi ranh giới thực tế đã ổn định. |
| Application container + constructor injection | Bắt đầu bằng cách cấp phụ thuộc hiện có trong đặc tả. Cân nhắc Hilt nếu số dependency và vòng đời nhiều đến mức cấu hình thủ công gây lỗi hoặc khó thử. |
| Route có kiểu và tham số tối thiểu | Dùng Jetpack Navigation. Chốt thư viện/phiên bản khi làm khung điều hướng dựa trên toolchain hiện tại và thử Back/khôi phục tab. Route chỉ mang ID hoặc loại hành động. Dữ liệu đọc lại từ repository. |
| Quy tắc trạng thái bền vững | Dùng ViewModel cho state màn, tham số route hoặc SavedState cho trạng thái điều hướng nhẹ. Khoản chờ phải sống qua đóng app nên lưu Room trước khi chuyển app. |
| Kiểm thử theo nghiệp vụ | Ưu tiên kiểm tra lưu lặp, đổi kỳ, migration, phục hồi lỗi và deep link khi thêm. Dùng fixture giả và clock có thể điều khiển cho phép tính ở ranh giới tuần/tháng. |
| WorkManager khi có đồng bộ nền thật | Xem xét ở Phase 2 khi cần hàng đợi đồng bộ bền vững và retry. Lõi Phase 1 tiếp tục dùng local và thao tác trực tiếp theo người dùng. |

## 3. Deep Link trong từng tình huống

| Tình huống | Chọn gì |
|---|---|
| Chuyển tab hoặc mở Chi tiết từ Lịch sử | Điều hướng nội bộ. Mở chi tiết bằng ID. Nếu giao dịch đã xoá hoặc không tồn tại, hiển thị trạng thái phù hợp và cho quay lại. |
| Widget mở Ghi khoản hoặc Quét QR ở 1B | Dùng hành động widget với Intent trỏ vào app, mang mã hành động cho phép. Khi mở lạnh, kiểm tra state rồi đưa vào route phù hợp. Với mục tiêu này chưa cần đăng ký URL công khai. |
| Khôn mở ngân hàng | Adapter tạo Intent theo khả năng đã thử của ngân hàng. Có fallback mở app hoặc sao chép. Luồng quay lại Khôn đọc khoản chờ đã lưu và chờ người dùng xác nhận. |
| Trang web hoặc email cần mở một màn Khôn | Làm khi có luồng yêu cầu, ví dụ xác minh tài khoản ở Phase 2 nếu phương thức auth cần. Nếu Khôn sở hữu tên miền và cần URL HTTPS mở app, xem xét Android App Links có xác minh. Kiểm tra đường dẫn, quyền và phiên đăng nhập. Không đưa số tiền hoặc số tài khoản vào URL. |

Nếu triển khai một điểm vào mới, thử mở lạnh, app đang chạy, nhấn lặp, đích không tồn tại và Back. Điểm vào mở màn, không tự lưu khoản. [Android App Links](https://developer.android.com/training/app-links/about) · [Hành động widget Glance](https://developer.android.com/develop/ui/compose/glance/user-interaction).

## 4. Quyết định còn mở theo mốc thực hiện

- PR foundation dùng Navigation Compose 2.9.7 và Kotlin Serialization cho route có kiểu. AppShell giữ trạng thái tab bằng saveState/restoreState. Nối và thử bộ lọc, vị trí cuộn với màn Lịch sử thật, rồi thử điểm vào widget ở 1B.
- Chốt minSdk chính thức sau khi kiểm tra yêu cầu thư viện và build trên ma trận thiết bị. Cấu hình app mẫu là bằng chứng build hiện tại.
- Kiểm chứng scanner, khả năng ngân hàng A/B/C và mẫu thông báo theo thiết bị và phiên bản. Định dạng và trải nghiệm bảo vệ tệp sao lưu cần quyết định trước mốc phục hồi.
- Quyết định backend, auth, đồng bộ nền và nhà cung cấp AI ở phase tương ứng. Xem xét Deep Link công khai ở phase sau nếu có luồng thực tế cần URL mở vào app.
