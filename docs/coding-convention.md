# Khôn — Coding Convention

Bản 0.4 · Quy ước mã nguồn dựa trên [kiến trúc đã duyệt của Khon](architecture.md). Đọc cùng [AGENTS](../AGENTS.md) và [hướng dẫn phát triển tính năng](feature-devguide.md).

## 1. Tổ chức project

Giữ một module Gradle `:app`. Đây là cây package đích dưới `com.khonsaving`, minh họa bằng màn Ghi Thu/Chi.

```text
com.khonsaving
├── core
│   ├── di                           # Hilt modules
│   ├── presentation.mvi             # MviViewModel.kt
│   ├── result                       # AppResult, AppError, safeCall, asResult
│   └── ui                           # component, theme, format
├── domain.ledger
│   ├── model
│   ├── repository                   # LedgerRepository, ManualEntryRepository
│   └── usecase                      # ObserveLedgerOverviewUseCase
├── data.ledger
│   ├── datasource.local             # LedgerDatabase, LedgerDao, entity
│   ├── mapper                       # Room model → Domain model
│   └── repository                   # LedgerRepositoryImpl, ManualEntryRepositoryImpl
├── feature
│   ├── home.presentation
│   └── entry.presentation
│       ├── EntryContract.kt
│       ├── EntryViewModel.kt
│       ├── EntryRoute.kt
│       ├── EntryScreen.kt
│       └── component/
├── navigation                       # AppShell, menu và đích điều hướng
├── KhonApplication.kt
└── MainActivity.kt
```

Với tính năng có nhiều đích độc lập, đặt bốn tệp theo từng màn trong `feature.<name>.presentation.<screen>`. Ví dụ `feature.history.presentation.list` và `feature.history.presentation.detail`. Khi nhiều màn thuộc một tính năng cùng dùng component, dùng `feature.<name>.presentation.component`. Component chung toàn app thuộc `core.ui.component`.

Dùng hậu tố `Destination` cho kiểu tham số Jetpack Navigation mới, ví dụ `EntryDestination`. Hậu tố `Route` dành cho composable nối ViewModel với Screen. Khi tổ chức lại màn đã có, giữ khả năng đọc tham số và khôi phục đích điều hướng hiện hành.

| Thành phần trong mỗi màn | Trách nhiệm |
|---|---|
| `XxxContract.kt` | Khai báo `XxxState` bất biến, `XxxIntent` và `XxxEffect` dạng `sealed interface`. Đặt các kiểu ở cùng tệp và giới hạn visibility theo nhu cầu. |
| `XxxViewModel.kt` | `@HiltViewModel`, kế thừa `MviViewModel<XxxState, XxxIntent, XxxEffect>`. Nhận Intent qua `onIntent`, gọi UseCase/interface repository, giảm State bằng `setState` và phát Effect bằng `sendEffect`. |
| `XxxRoute.kt` | Điểm nối màn với ViewModel và hệ thống. Lấy ViewModel qua Hilt, thu State và Effect theo vòng đời, chuyển Effect thành điều hướng, snackbar hoặc thao tác Android. Đưa State và callback Intent vào Screen. |
| `XxxScreen.kt` | Composable trình bày UI từ State, gửi callback Intent. Có thể giữ state thuần UI như cuộn và focus. Preview dựng trực tiếp bằng state mẫu. |
| `component/` | Composable riêng cho màn, như bàn phím số hoặc bảng chọn danh mục. Nhận dữ liệu và callback qua tham số. |

Giữ chiều phụ thuộc `Presentation → Domain ← Data`. Đặt nghiệp vụ theo nhóm ở `domain.<nghiệp-vụ>` và nguồn dữ liệu tương ứng ở `data.<nghiệp-vụ>`. Với mỗi `XxxRepository.kt`, đặt lớp thực thi `XxxRepositoryImpl.kt` trong `data.<nghiệp-vụ>.repository` và nối bằng Hilt ở `core.di`. Data ánh xạ Entity/DTO tại biên rồi trả kiểu Domain. Presentation ánh xạ kết quả nghiệp vụ sang State hoặc Effect. Thêm `datasource.remote`, `dto`, `core.network` hoặc `core.storage` khi có trách nhiệm thực tế. Xem [kiến trúc Android](architecture.md).

## 2. Tên và định dạng Kotlin

| Đối tượng | Ví dụ | Quy ước |
|---|---|---|
| Kiểu, tệp, composable hiển thị | `EntryState`, `EntryIntent`, `EntryEffect`, `EntryContract.kt`, `EntryScreen` | Tên tiếng Anh, PascalCase. Dùng cùng tiền tố cho các kiểu và tệp của một màn. |
| Hàm và thuộc tính | `saveTransaction()`, `amountVnd`, `isSaving` | camelCase, động từ cho thao tác và đơn vị rõ với tiền/thời gian. |
| Hằng và tài nguyên | `DEFAULT_PAGE_SIZE`, `entry_save_button` | UPPER_SNAKE_CASE cho hằng; snake_case cho tài nguyên Android. |
| Test | `savingTwiceCreatesOneTransaction` | Tên mô tả hành vi và kết quả, ưu tiên các trường hợp có nguy cơ gây lỗi. |

Dùng Kotlin style guide với bốn dấu cách. Ưu tiên `val`, kiểu bất biến cho state, `private`/ `internal` khi phù hợp và nullability có nghĩa. Xử lý đầu vào thay vì ép `!!`. Dùng trạng thái/lỗi có kiểu khi có nhiều kết quả nghiệp vụ. Bình luận giải thích lý do hoặc giới hạn và viết bằng tiếng Việt (KDoc, `//`, XML, Gradle); tên kiểu, hàm, biến và test giữ tiếng Anh. Dùng formatter của Android Studio trước khi bổ sung công cụ lint riêng vào project. [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).

## 3. Màn hình, lỗi và thao tác nền

- Route lấy ViewModel, thu State theo vòng đời, thu Effect ở một collector và xử lý kết quả từ hệ thống. Screen chỉ render State và gửi Intent, không phụ thuộc ViewModel, NavController, repository hoặc launcher Android. Route nội bộ có kiểu, mang ID hoặc tham số nhỏ. Dữ liệu cần giữ sau khi Android đóng tiến trình lưu ở nguồn bền vững theo đặc tả.
- Dùng `strings.xml` cho văn bản hướng người dùng. Áp màu, kiểu chữ và khoảng cách theo token. Nút icon có nhãn truy cập. Preview dùng dữ liệu giả cho trạng thái thường, rỗng và lỗi phù hợp với màn đang làm.
- Kết quả từ tầng dữ liệu tách hai loại. Lỗi hạ tầng (Room, mạng, Firebase) dùng `AppResult<T>` với `AppError` trong `core.result`. Kết quả nghiệp vụ như `PostResult` hay `CategoryResult` vẫn là kiểu riêng của từng repository và nằm trong giá trị thành công, ví dụ `AppResult<CategoryResult>`. Repository bọc lệnh suspend bằng `safeCall { }` và luồng bằng `.asResult()`; hai hàm này luôn ném lại `CancellationException`. ViewModel không dùng `runCatching` hay `catch { emit(null) }` để quy lỗi về `null`. Bộ đổi lỗi mặc định là `toLocalError()` (Room, tệp: ngoại lệ I/O là lỗi lưu trữ); repository dùng mạng hoặc Firebase truyền `toRemoteError()`, trong đó ngoại lệ I/O là lỗi mạng, và thêm nhánh riêng cho đăng nhập hay quyền. Câu báo lỗi theo loại lỗi lấy từ `AppError.messageRes()`. `loading` và `failed` vẫn là trạng thái giao diện trong `State` của từng màn, không đưa vào `AppResult`.
- Đặt I/O ở lớp dữ liệu hoặc adapter phù hợp. ViewModel không giữ Activity hoặc View. Tôn trọng hủy coroutine. Hiển thị lỗi theo hành động người dùng có thể thực hiện, giữ dữ liệu nhập khi thao tác hồi phục được.
- Lệnh mở ngân hàng, picker hoặc xin quyền được phát dưới dạng Effect sau Intent tương ứng. Kết quả từ hệ thống đi về dưới dạng Intent mới. Dùng State cho trạng thái hiển thị cần dựng lại. Chống bấm lặp ở ViewModel và bảo đảm ghi đúng một lần ở Data.

## 4. Nhất quán dữ liệu và chất lượng

- Dùng kiểu nguyên cho VND, trở về quy tắc [mô hình dữ liệu](../../docs/architecture/DATA_MODEL.md) khi xử lý kỳ báo cáo, ID, ngưỡng và khoản chờ. Truyền ID qua điều hướng. Kiểm thử migration và giữ schema xuất trong mã nguồn khi Room được thêm.
- Tách nội dung hiển thị khỏi dữ liệu nhạy cảm và tránh log payload tài chính. Giữ khóa ký, keystore và cấu hình riêng của máy ngoài kho mã.
- Thêm dependency có lý do và giữ version catalog. Nêu tác động đến build, minSdk, quyền, offline và dữ liệu nếu phụ thuộc mới ảnh hưởng các phần này.
- Kiểm tra theo rủi ro: unit test cho quy tắc tiền/kỳ và parser, test database cho ghi lặp/migration, thiết bị thật cho camera, quyền, app ngân hàng và vòng đời. Đối chiếu [ca kiểm chứng](../../docs/architecture/TECHNICAL_VALIDATION.md).
