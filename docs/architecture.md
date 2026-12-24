# Khôn — Kiến trúc Android và lựa chọn công nghệ

Bản 1.3 · **Kiến trúc đã được chủ dự án duyệt**. Đây là nguồn quyết định kỹ thuật trong `Khon/`. Bản 1.3 chuẩn hóa package `domain`, `data`, `feature` và tên `RepositoryImpl` theo sơ đồ cấu trúc. [Kiến trúc Bước 4](../../docs/architecture/ARCHITECTURE.md) · [Mô hình sổ](../../docs/architecture/DATA_MODEL.md).

## 1. Kiến trúc đã chốt

| Quyết định | Áp dụng trong Khôn |
|---|---|
| Clean Architecture + SOLID | Chia tầng Presentation, Domain và Data trong một module `:app`. Presentation và Data phụ thuộc vào contract của Domain. Dùng Hilt lắp ghép implementation ở biên ứng dụng. |
| MVI + UDF | Mỗi màn có `XxxContract.kt`, `XxxViewModel.kt`, `XxxRoute.kt`, `XxxScreen.kt` và package `component` cho UI riêng. ViewModel kế thừa `MviViewModel<State, Intent, Effect>`. Screen gửi Intent. Route thu State theo vòng đời và là nơi duy nhất thu Effect của màn. |
| Repository + UseCase | `XxxRepository` thuộc `domain.<nghiệp-vụ>.repository`. `XxxRepositoryImpl` thuộc `data.<nghiệp-vụ>.repository`. Hilt cấp interface cho nơi sử dụng. ViewModel gọi UseCase cho nghiệp vụ nhiều bước hoặc dùng chung. Truy vấn đơn giản có thể gọi trực tiếp interface repository. |
| Room Database + Flow | Room là nguồn sổ trên máy. Truy vấn theo dõi dùng `Flow`, lệnh ghi dùng `suspend`. Các thay đổi liên quan cùng một giao dịch khi cần. Room phát trạng thái sau commit để Lịch sử và Báo cáo đọc cùng dữ liệu. Export schema và kiểm tra migration. |
| DataStore Preferences | Giữ Sáng/Tối/Theo máy, ẩn số và các tùy chọn nhỏ theo thiết bị. Giao dịch, khoản chờ và dữ liệu nghiệp vụ của sổ nằm trong Room. Quyền camera/thông báo đọc từ trạng thái hệ điều hành. |
| Animation | Dùng API Compose sẵn có cho hiện/ẩn trạng thái, phản hồi lưu, dấu chỉ tab và chuyển màn khi có ích. Hoàn tất nghiệp vụ độc lập với animation. Kiểm cả trường hợp người dùng giảm hoặc tắt chuyển động. |
| Bottom Navigation | Giữ thiết kế icon-only và nút quét ở giữa. Trang chủ, Lịch sử, Báo cáo, Cài đặt là các điểm đến. Quét là hành động mở màn, bấm Back quay lại nơi vừa mở. Kiểm việc giữ bộ lọc và vị trí cuộn khi đổi tab. |
| Deep Link | **Phase 1 chưa triển khai Deep Link công khai vào Khôn.** Dùng route nội bộ có kiểu. Điểm vào từ widget và việc mở app ngân hàng xử lý riêng theo mục 3. |

Luồng Ghi Thu/Chi đi từ **Screen → Intent → ViewModel → ManualEntryRepository → ManualEntryRepositoryImpl → Room commit → ViewModel cập nhật State → Screen**. Sau commit, truy vấn Flow qua `LedgerRepository` cập nhật Trang chủ. Với thao tác cần đóng màn, ViewModel phát Effect và Route xử lý điều hướng. Ràng buộc chống ghi lặp nằm ở tầng dữ liệu.

Tài liệu nền: [Android Architecture Recommendations](https://developer.android.com/topic/architecture/recommendations), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [Compose Animation](https://developer.android.com/develop/ui/compose/animation/quick-guide), [Jetpack Navigation](https://developer.android.com/guide/navigation).

## 2. Cấu trúc và quy ước kỹ thuật

| Quy ước | Cách áp dụng |
|---|---|
| Một Activity và một Gradle module | Tổ chức `feature`, `domain`, `data` và `core` ngang cấp trong `:app`. Đặt màn trong `feature.<name>.presentation` và gom nghiệp vụ/dữ liệu theo nhóm trách nhiệm. AppShell giữ đồ thị điều hướng toàn app. Tra [cây package](coding-convention.md). |
| Hilt + constructor injection | Hilt quản lý đồ thị phụ thuộc. Room và repository thuộc phạm vi ứng dụng. Dùng `@HiltViewModel` cho state theo đích điều hướng và cấp tham số qua SavedStateHandle. Compiler chạy qua KSP. Đây là quyết định cập nhật khi triển khai F04. |
| Route có kiểu và tham số tối thiểu | Dùng Jetpack Navigation. Chốt thư viện/phiên bản khi làm khung điều hướng dựa trên toolchain hiện tại và thử Back/khôi phục tab. Route chỉ mang ID hoặc loại hành động. Dữ liệu đọc lại từ repository. |
| Quy tắc trạng thái bền vững | Dùng ViewModel cho state màn, tham số route hoặc SavedState cho trạng thái điều hướng nhẹ. Khoản chờ phải sống qua đóng app nên lưu Room trước khi chuyển app. |
| Kiểm thử theo nghiệp vụ | Ưu tiên kiểm tra lưu lặp, đổi kỳ, migration, phục hồi lỗi và deep link khi thêm. Dùng fixture giả và clock có thể điều khiển cho phép tính ở ranh giới tuần/tháng. |
| WorkManager khi có đồng bộ nền thật | Xem xét ở Phase 2 khi cần hàng đợi đồng bộ bền vững và retry. Lõi Phase 1 tiếp tục dùng local và thao tác trực tiếp theo người dùng. |

### 2.1. Trách nhiệm theo tầng

| Tầng | Trách nhiệm và hướng phụ thuộc |
|---|---|
| **Presentation** | `feature.<name>.presentation` quản lý UI, contract MVI và kết nối điều hướng. ViewModel phụ thuộc vào UseCase hoặc interface repository của Domain. Giữ model hiển thị ở Presentation khi khác dữ liệu nghiệp vụ. |
| **Domain** | `domain.<nghiệp-vụ>.model`, `repository` và `usecase` giữ model, interface và quy tắc nghiệp vụ. Domain dùng Kotlin và có thể công bố `Flow` cho truy vấn quan sát. Các kiểu Room, Compose, Android SDK và Hilt nằm ngoài Domain. Ghi Thu/Chi và Trang chủ cùng dùng `domain.ledger`. |
| **Data** | `data.<nghiệp-vụ>.datasource.local` giữ Room, DAO và entity. Thêm `datasource.remote` và `dto` khi có API. `mapper` chuyển dữ liệu sang kiểu Domain. `repository` chứa các lớp `XxxRepositoryImpl`, giữ transaction và khóa chống lặp. |
| **Core và lắp ghép** | `core.di` cấp dependency và ánh xạ interface → implementation. `core.presentation.mvi` giữ ViewModel nền. `core.ui` chứa component, theme và formatter dùng chung. Adapter dùng riêng cho một nguồn nằm trong `data.<nghiệp-vụ>.datasource`; chỉ thêm adapter dùng chung ở `core.platform` khi có nhu cầu thực tế. |

Áp dụng SOLID vào ranh giới cụ thể. Tách UI, điều phối và lưu trữ theo trách nhiệm. Có thể thêm nguồn nhập bằng adapter mới trong khi tái sử dụng lệnh ghi sổ. Implementation và fake repository giữ cùng cam kết về tiền, ID và lỗi. Chia interface theo nhóm thao tác mà caller sử dụng. Hilt nối implementation với interface Domain qua constructor injection. Tạo package và UseCase khi có trách nhiệm thực tế để đặt vào.

### 2.2. Nền MVI dùng chung

- Đặt `MviViewModel<State, Intent, Effect>` tại `core.presentation.mvi`, dựa trên lớp mẫu người dùng cung cấp. Giữ API `onIntent(intent)`, `setState { … }`, `sendEffect(effect)` và `withLoading { … }`. Base class giữ `MutableStateFlow` nội bộ và công bố `StateFlow<State>` chỉ đọc. Effect đi qua `Channel.BUFFERED` và được công bố dưới dạng `Flow<Effect>`.
- State là dữ liệu bất biến để dựng lại màn, gồm giá trị nhập, lỗi theo trường, xác nhận đang mở và kết quả cần tiếp tục. Route dùng `collectAsStateWithLifecycle` cho State và một collector Effect theo `repeatOnLifecycle(STARTED)`. Effect phù hợp với điều hướng, snackbar, mở picker, xin quyền hoặc ghi clipboard. Kết quả từ picker, quyền và hệ thống quay về ViewModel dưới dạng Intent.
- Effect sống trong vòng đời ViewModel và được tiêu thụ bởi một Route. Với giao dịch đã commit hoặc nháp cần mở lại sau khi tiến trình bị đóng, khôi phục theo ID và dữ liệu Room. Dùng `SavedStateHandle` cho tham số route và dữ liệu UI nhẹ cần khôi phục.
- `withLoading` hỗ trợ nhiều coroutine còn hoạt động và công bố `isLoading` chỉ đọc khi màn cần. Chọn một nguồn hiển thị loading cho mỗi thao tác. Trạng thái `isSaving` hoặc xử lý intent tuần tự bảo vệ thao tác gửi lặp. Repository và Room vẫn phải giữ tính ghi đúng một lần theo ID.

**Áp dụng trong repo.** Ghi Thu/Chi dùng `ManualEntryRepository` → `ManualEntryRepositoryImpl`. Trang chủ dùng `ObserveLedgerOverviewUseCase` → `LedgerRepository` → `LedgerRepositoryImpl`. Hai implementation dùng chung `LedgerDatabase`. Khi đổi package chứa lớp Room, chuyển thư mục lịch sử schema theo tên đầy đủ của lớp. Giữ đường dẫn tệp DB trên thiết bị, phiên bản Room và nội dung schema khi thay đổi chỉ là tổ chức mã. [Kế hoạch và ca kiểm thử F04](ghi-thu-chi-plan.md).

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
