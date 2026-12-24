# Quy ước phát triển Android của Khôn

Áp dụng trong `Khon/`. Đọc cùng [quy ước cấp dự án](../AGENTS.md). Chủ dự án tham gia trực tiếp, có AI hỗ trợ. Mỗi thay đổi nên nhỏ, dễ review và có hướng chạy lại trên máy của chủ dự án.

## Phạm vi công việc dev

- Giữ mã, kiểm thử và tài liệu kỹ thuật cần review trong `Khon/`. Lưu quy ước và tài liệu triển khai dùng lâu dài trong `Khon/docs/`. Khi review, ưu tiên diff mã, cách chạy và kết quả kiểm tra có thể lặp lại.
- Khi làm dev, chỉ đọc `PLAN.md`, `docs/` cấp dự án, các bản xuất và Google Drive để tham chiếu. Không tự cập nhật các tài liệu đó, không sửa `DRIVE_SYNC.json` và không đồng bộ thay đổi của `Khon/` lên Drive. Chỉ mở rộng phạm vi khi chủ dự án yêu cầu riêng. Quy ước này áp dụng thay yêu cầu đồng bộ tài liệu chung đối với công việc dev trong `Khon/`.

## Chọn skill theo tác vụ

Chọn theo đầu ra người dùng yêu cầu. Nếu người dùng gọi đích danh một skill, dùng skill đó trong phạm vi được giao. Với tác vụ thuộc một nhóm, mở trực tiếp đúng một `SKILL.md` theo bảng.

| Tác vụ chính | Skill |
|---|---|
| Figma, bố cục màn, theme, typography, component, AppShell hoặc hành vi điều hướng | [khon-uiux](.agents/skills/khon-uiux/SKILL.md) |
| Kiến trúc, phân lớp, state, DI, schema, Room, DataStore hoặc quy tắc sổ | [khon-architecture](.agents/skills/khon-architecture/SKILL.md) |
| Tích hợp QR, app ngân hàng, thông báo, quyền Android hoặc widget | [khon-android-integrations](.agents/skills/khon-android-integrations/SKILL.md) |
| Build, lint, chẩn đoán lỗi kiểm thử hoặc nghiệm thu trên thiết bị là đầu ra chính | [khon-android-validation](.agents/skills/khon-android-validation/SKILL.md) |
| Lập kế hoạch, triển khai hoặc review một luồng tính năng gồm nhiều nhóm công việc thực chất | [khon-android-dev](.agents/skills/khon-android-dev/SKILL.md) |

- Với việc đơn giản đã có đủ hướng dẫn trong yêu cầu hoặc `AGENTS.md`, thực hiện trực tiếp.
- Với tác vụ nhiều nhóm, chỉ mở skill chuyên biệt khi đến bước cần hướng dẫn của nhóm đó. Liên kết trong skill và tài liệu tham chiếu chỉ đọc khi cần cho quyết định hiện tại.
- Chạy build, lint hoặc test thường lệ theo mục bàn giao bên dưới. Chỉ mở skill kiểm chứng khi đầu ra chính là kiểm chứng hoặc khi gặp vấn đề cần hướng dẫn chuyên sâu.

## Nguồn quyết định

- [Kiến trúc đã duyệt trong Khon](docs/architecture.md) là nguồn quyết định kỹ thuật cho mã Android. Áp dụng cùng [Coding Convention](docs/coding-convention.md) và [Feature Development Guide](docs/feature-devguide.md). [Git Flow](docs/git-flow.md) là đề xuất riêng chờ duyệt. Việc viết mã tính năng chờ yêu cầu triển khai.

- Phạm vi và nghiệp vụ theo [PLAN](../PLAN.md), [URD](../docs/URD.md) và [backlog](../FEATURE_BACKLOG.md). Thứ tự thực hiện theo [Bước 6](../docs/06-build-app/DEVELOPMENT_PLAN.md). Tra [ma trận quyết định](../docs/architecture/DECISION_REVIEW.md) để phân biệt phần đã duyệt, cần duyệt và cần thử.
- Tham chiếu [kiến trúc Bước 4](../docs/architecture/ARCHITECTURE.md) và [mô hình dữ liệu](../docs/architecture/DATA_MODEL.md). Giao diện theo [hệ thiết kế](../docs/uiux/DESIGN_SYSTEM.md) và [mã màn Figma](../docs/uiux/SCREEN_INVENTORY.md). Thay đổi hành vi ảnh hưởng đến người dùng cần ghi rõ nguồn và kết quả nghiệm thu.
- Phase 1 chạy cục bộ và dùng ngay. Tài khoản, đồng bộ và AI thuộc các Phase sau. Giữ bố cục Trang chủ đã duyệt, menu icon-only có nút quét ở giữa và một bảng màu xanh ngọc với Sáng/Tối/Theo máy.

## Quy tắc triển khai

- Giữ Kotlin/Compose, một module `:app`, Clean Architecture và SOLID. Dùng `feature`, `domain`, `data` và `core` ngang cấp. Chiều phụ thuộc là Presentation → Domain ← Data. `XxxRepository` thuộc `domain.<nghiệp-vụ>.repository`, `XxxRepositoryImpl` thuộc `data.<nghiệp-vụ>.repository` và `core.di` nối hai bên qua Hilt. Dùng UseCase cho nghiệp vụ nhiều bước hoặc dùng chung. Room + Flow là nguồn dữ liệu sổ, DataStore Preferences giữ tùy chọn thiết bị.
- Dùng MVI + UDF cho các màn feature. Mỗi màn có `XxxContract.kt` chứa State/Intent/Effect, `XxxViewModel.kt` kế thừa `MviViewModel<State, Intent, Effect>`, `XxxRoute.kt` thu State/Effect theo vòng đời và `XxxScreen.kt` dựng UI từ State rồi gửi Intent. Component UI riêng ở package `component`. Xem [kiến trúc Android](docs/architecture.md) và [Coding Convention](docs/coding-convention.md).
- Dùng route nội bộ có kiểu, Bottom Navigation theo Figma và Compose Animation cho phản hồi giao diện. Phase 1 chưa triển khai Deep Link công khai vào Khôn. Widget dùng điểm vào nội bộ khi làm 1B. Adapter mở ngân hàng có ca thử riêng và thao tác quay về app không xác nhận giao dịch.
- Lưu VND bằng số nguyên dương, xác định Thu/Chi bằng loại khoản. Giữ ID ổn định và ghi chống lặp ở tầng dữ liệu. Thay schema Room phải có đường nâng cấp và kiểm tra giữ đúng tiền, ngày và quan hệ dữ liệu cũ. Giữ ngày nghiệp vụ theo đặc tả báo cáo.
- Lịch sử tìm theo ghi chú hoặc số tiền. Khoản chờ chưa được cộng vào báo cáo. Trước khi mở app ngân hàng, lưu nháp có thể tiếp tục. Khi quay lại, chỉ ghi sổ sau xác nhận của người dùng và bảo đảm bấm lặp chỉ ghi một lần.
- Khôi phục sổ theo thứ tự kiểm tra tệp → xem trước → xác nhận → sao lưu sổ hiện tại → thay sổ. Nếu huỷ hoặc có lỗi, giữ dữ liệu hiện tại. Dùng luồng xử lý nhất quán cho nhật ký, Lịch sử và Báo cáo.
- Xác minh từng khả năng QR, tự điền và thông báo theo app, OS và phiên bản đã thử. Khi thử tích hợp thanh toán, dừng ở màn kiểm tra thông tin. Dùng fixture giả hoặc đã ẩn danh. Không ghi dữ liệu giao dịch nhạy cảm, tài khoản, OTP hay toàn văn thông báo vào log, kho mã hoặc Drive dự án.
- Thay đổi minSdk, targetSdk, application ID, phiên bản Gradle hoặc thư viện phải có lý do và kiểm tra cấu hình liên quan. Samsung A23 là một máy thử, không đặt điều kiện theo hãng/model cho các chức năng cốt lõi. Giữ khóa ký, mật khẩu và `local.properties` ngoài kho mã.

## Khoảng cách màn hình UI/UX

- Trên mọi màn, vùng nội dung chính cách mép vùng an toàn `16.dp` mỗi bên. Phần tử đầu tiên của màn, kể cả tiêu đề hoặc thanh công cụ, bắt đầu `12.dp` dưới cạnh dưới của thanh trạng thái. Nền màn hình có thể phủ tới mép thiết bị.
- Trong Compose, `AppShell` áp dụng inset từ `Scaffold` và khoảng cách chung cho nội dung. Các màn trong `NavHost` dùng khoảng cách này trực tiếp, tránh cộng lại inset thanh trạng thái hoặc khoảng cách chung ở màn con.
- Áp dụng quy tắc này khi thiết kế, triển khai và review UI theo [khon-uiux](.agents/skills/khon-uiux/SKILL.md).

## Kiểm chứng và bàn giao thay đổi

1. Dùng Gradle Wrapper trong `Khon/`. Phần thay đổi ảnh hưởng code build tối thiểu bằng `.\gradlew.bat :app:assembleDebug`. Chạy lint, unit test hoặc test trên thiết bị tương ứng với rủi ro của việc đang làm. `connectedDebugAndroidTest` cần thiết bị/emulator.
2. Với thay đổi dữ liệu, chọn ca bắt lỗi thực tế như lưu lặp, mở lại app, chuyển kỳ, migration hoặc lỗi phục hồi. Với QR/quyền/vòng đời, ghi đúng ca đã chạy và máy đã thử. Dùng [ca kiểm chứng Bước 4](../docs/architecture/TECHNICAL_VALIDATION.md).
3. Báo rõ tệp đã sửa, cách chủ dự án chạy lại, kết quả đã xác minh và việc còn chờ. Khi kết quả chỉ do chủ dự án báo, ghi rõ nguồn xác nhận. Không đánh dấu chức năng hoàn thành chỉ vì đã build thành công.
4. Khi có thay đổi đáng ghi lại, cập nhật tài liệu dev tương ứng trong `Khon/docs/` và trỏ từ phần bàn giao tới nội dung đó.
