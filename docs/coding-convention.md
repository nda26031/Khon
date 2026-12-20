# Khôn — Coding Convention

Bản 0.2 · Quy ước mã nguồn dựa trên [kiến trúc đã duyệt của Khon](architecture.md). Các quy ước định dạng và tên là hướng dẫn làm việc. Đọc cùng [AGENTS](../AGENTS.md), [kiến trúc](../../docs/architecture/ARCHITECTURE.md) và [hướng dẫn phát triển tính năng](feature-devguide.md).

## 1. Tổ chức project

Giữ một module Gradle `:app`. Chia package khi có chức năng sử dụng. `MainActivity` và `ui/theme` đang có trong project mẫu. Cấu trúc dưới đây là hướng tổ chức khi thêm tính năng.

| Package dưới `com.khonsaving` | Trách nhiệm |
|---|---|
| `feature.<name>` | Route, màn Compose, UI state và ViewModel của tính năng. Ví dụ `feature.entry`, `feature.history`. |
| `ui.theme` / `designsystem` | Token, font, icon, component dùng chung theo Figma. Đưa thành phần vào đây khi có nhu cầu dùng chung thực tế. |
| `ledger` | Kiểu và quy tắc nghiệp vụ của sổ. Đặt use case ở đây nếu cần gom quy tắc nhiều bước hoặc dùng lại giữa các màn. |
| `storage` | Room, DAO, migration, DataStore và triển khai repository local. |
| `integration` | Điểm tiếp xúc Android và dịch vụ ngoài cho camera, QR, app ngân hàng, thông báo hoặc tệp. |

Áp dụng SOLID ở ranh giới có trách nhiệm rõ và giữ luồng UI theo MVVM + UDF. Compose hiển thị state và gửi hành động. ViewModel xử lý trạng thái, gọi Repository cho dữ liệu hoặc UseCase cho quy tắc nhiều bước và dùng chung. Dữ liệu đi từ nguồn lưu trữ lên UI, thao tác người dùng đi ngược về lớp xử lý. Quy tắc tính tiền và chuyển trạng thái khoản nằm ở lớp nghiệp vụ/dữ liệu để nhiều màn dùng cùng một kết quả. [Khuyến nghị kiến trúc Android](https://developer.android.com/topic/architecture/recommendations).

## 2. Tên và định dạng Kotlin

| Đối tượng | Ví dụ | Quy ước |
|---|---|---|
| Kiểu, tệp, composable hiển thị | `EntryUiState`, `EntryViewModel.kt`, `EntryScreen` | Tên tiếng Anh, PascalCase. Tên tệp theo khai báo chính hoặc chủ đề. |
| Hàm và thuộc tính | `saveTransaction()`, `amountVnd`, `isSaving` | camelCase, động từ cho thao tác và đơn vị rõ với tiền/thời gian. |
| Hằng và tài nguyên | `DEFAULT_PAGE_SIZE`, `entry_save_button` | UPPER_SNAKE_CASE cho hằng; snake_case cho tài nguyên Android. |
| Test | `savingTwiceCreatesOneTransaction` | Tên mô tả hành vi và kết quả, ưu tiên các trường hợp có nguy cơ gây lỗi. |

Dùng Kotlin style guide với bốn dấu cách. Ưu tiên `val`, kiểu bất biến cho state, `private`/ `internal` khi phù hợp và nullability có nghĩa. Xử lý đầu vào thay vì ép `!!`. Dùng trạng thái/lỗi có kiểu khi có nhiều kết quả nghiệp vụ. Bình luận giải thích lý do hoặc giới hạn. Dùng formatter của Android Studio trước khi bổ sung công cụ lint riêng vào project. [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).

## 3. Màn hình, lỗi và thao tác nền

- Một màn nhận state và callback. Khi tách Route/Screen, Route kết nối ViewModel, điều hướng và API hệ thống; Screen nhận dữ liệu để preview độc lập. Thu Flow theo lifecycle và giữ `MutableStateFlow` nội bộ. Route nội bộ có kiểu, mang ID hoặc tham số nhỏ. Phase 1 chưa triển khai Deep Link công khai. Dữ liệu cần giữ sau khi Android đóng tiến trình lưu ở nguồn bền vững theo đặc tả.
- Dùng `strings.xml` cho văn bản hướng người dùng. Áp màu, kiểu chữ và khoảng cách theo token. Nút icon có nhãn truy cập. Preview dùng dữ liệu giả cho trạng thái thường, rỗng và lỗi phù hợp với màn đang làm.
- Đặt I/O ở lớp dữ liệu hoặc adapter phù hợp. ViewModel không giữ Activity hoặc View. Tôn trọng hủy coroutine. Hiển thị lỗi theo hành động người dùng có thể thực hiện, giữ dữ liệu nhập khi thao tác hồi phục được.
- Lệnh mở ngân hàng, picker hoặc xin quyền xuất phát từ thao tác người dùng. Khi màn tái tạo, không phát lại việc mở ngân hàng chỉ vì state được đọc lại. Chống bấm lặp ở UI và bảo đảm đúng một lần ở tầng ghi.

## 4. Nhất quán dữ liệu và chất lượng

- Dùng kiểu nguyên cho VND, trở về quy tắc [mô hình dữ liệu](../../docs/architecture/DATA_MODEL.md) khi xử lý kỳ báo cáo, ID, ngưỡng và khoản chờ. Truyền ID qua điều hướng. Kiểm thử migration và giữ schema xuất trong mã nguồn khi Room được thêm.
- Tách nội dung hiển thị khỏi dữ liệu nhạy cảm và tránh log payload tài chính. Giữ khóa ký, keystore và cấu hình riêng của máy ngoài kho mã.
- Thêm dependency có lý do và giữ version catalog. Nêu tác động đến build, minSdk, quyền, offline và dữ liệu nếu phụ thuộc mới ảnh hưởng các phần này.
- Kiểm tra theo rủi ro: unit test cho quy tắc tiền/kỳ và parser, test database cho ghi lặp/migration, thiết bị thật cho camera, quyền, app ngân hàng và vòng đời. Đối chiếu [ca kiểm chứng](../../docs/architecture/TECHNICAL_VALIDATION.md).
