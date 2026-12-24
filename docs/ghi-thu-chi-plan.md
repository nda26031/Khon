# Kế hoạch Ghi Thu/Chi · Phase 1A

**F04 · P0 · mốc 1A.1 · DEV-07 → DEV-08.** Quyết định triển khai và kịch bản nghiệm thu. Mục 6 dành cho kiểm thử trên A23.

Tài liệu ghi lại đợt triển khai F04 và các lần kiểm thử lại sau khi chuyển Ghi Thu/Chi sang MVI và chia package. Xem [kiến trúc Android](architecture.md).

## 1. Phạm vi và thứ tự phụ thuộc

Từ Trang chủ, người dùng bấm **Thu** hoặc **Chi**, nhập tiền, chọn danh mục, chỉnh ngày và ghi chú khi cần, rồi lưu vào sổ trên máy. Màn xác nhận cho phép **Xong**, **Ghi thêm khoản** hoặc **Hoàn tác**. Cả hai chiều dùng được khi bật chế độ máy bay và dùng Khôn với tư cách khách. Phạm vi truy vết: UR-HM-02, UR-TX-01 đến 06, UC-01 và BR-01/03/06/10. [URD](../../docs/URD.md) · [PLAN](../../PLAN.md) · [Backlog](../../FEATURE_BACKLOG.md) · [Kế hoạch Bước 6](../../docs/06-build-app/DEVELOPMENT_PLAN.md).

- **F01** cung cấp sổ Room. **F03** cung cấp danh mục mặc định và thao tác thêm theo tên trong trình chọn. **F02** là phụ thuộc của mốc 1A.1 theo backlog. Bản demo dùng danh mục seed và có thể làm trước khi hoàn thiện onboarding. Luồng lưu thủ công hoạt động với danh sách ngân hàng trống.
- **F11/F12** dùng dữ liệu đã ghi cho Lịch sử và Báo cáo. F04 bàn giao truy vấn và dữ liệu nhất quán. Có thể nghiệm thu Room trước qua Database Inspector hoặc kiểm thử DAO, rồi nghiệm thu hiển thị khi các màn đọc sổ sẵn sàng.
- Quét QR, nguồn thu từ thông báo, chuyển khoản giữa tài khoản, quản lý số dư, sao lưu, widget và đồng bộ có đầu việc riêng.
- Trang chủ mở form qua route Thu/Chi và đọc tổng kỳ cùng bốn khoản gần đây từ Room. Lịch sử và Báo cáo có đích điều hướng riêng và sẽ nối dữ liệu thật theo F11/F12.

## 2. Room và quy tắc ghi sổ

| Phần | Kế hoạch triển khai |
|---|---|
| Khởi tạo DB | Room và KSP khai báo qua version catalog. Hilt cấp DB và repository dùng chung ở phạm vi ứng dụng. DB nằm trong thư mục Android loại khỏi tự động sao lưu. Export schema phiên bản đầu. Từ lần đổi schema đầu tiên, kiểm tra ID, tiền, ngày, danh mục và trạng thái trước/sau nâng cấp. |
| `categories` | Seed theo loại bằng ID cố định, có thể chạy lại mà không tạo trùng hay ghi đè danh mục người dùng đã sửa. Khóa duy nhất theo loại và tên chuẩn hóa. Chỉ đưa danh mục đang hiện và đúng loại vào trình chọn khoản mới. Khoản cũ vẫn đọc được tên danh mục đã ẩn. |
| `transactions` | UUID ổn định, loại Thu/Chi, `amountVnd` kiểu `Long` dương, ngày nghiệp vụ, danh mục có khóa ngoại, ghi chú tùy chọn, nguồn ghi tay và mốc kỹ thuật tạo/sửa/xóa. Ghi và kiểm tra danh mục cùng loại còn khả dụng trong cùng transaction. Trạng thái xóa mềm dùng chung quy ước của sổ. |
| `drafts` | Nháp ghi tay có cùng UUID, nguồn, trạng thái và giá trị đã nhập. Nháp có thể thiếu trường. Nháp đã giữ chuyển `POSTED` và liên kết giao dịch trong cùng transaction khi lưu thành công. `DRAFT` và `CANCELLED` nằm ngoài truy vấn sổ. |
| Đọc sổ | DAO phát Flow sau commit. Danh sách và tổng lọc khoản đã ghi, chưa xóa, theo khoảng ngày đầu kỳ bao gồm và cuối kỳ loại trừ. Căn ngày nghiệp vụ theo `Asia/Ho_Chi_Minh`; thời điểm kỹ thuật lưu UTC. Kiểm tra truy vấn qua mốc ngày/tháng và phần tổng hợp khi nối Báo cáo. |

**Ranh giới thực hiện.** `feature.entry.presentation` giữ Contract, Route, Screen, ViewModel và component. ViewModel nhận Intent từ Screen và gọi `ManualEntryRepository` trong `domain.ledger.repository`. `ManualEntryRepositoryImpl` trong `data.ledger.repository` thực hiện đọc/ghi qua Room. DataStore giữ tùy chọn thiết bị, dữ liệu sổ và nháp giữ trong Room. [Kiến trúc Android](architecture.md) · [Coding Convention](coding-convention.md) · [Feature Development Guide](feature-devguide.md) · [Mô hình dữ liệu](../../docs/architecture/DATA_MODEL.md).

**Một lần bấm lưu thành công tạo một khoản.**

1. Cấp UUID trước lần lưu đầu tiên và giữ qua tái tạo màn, thử lại và mở nháp đã lưu. Route chỉ truyền loại lúc mở mới hoặc ID cần mở lại. Giữ dữ liệu nhập trong state, dùng trạng thái khôi phục Android cho tình huống tái tạo và Room cho nháp người dùng đã chọn giữ.
2. Khi Lưu, kiểm tra các trường, chuyển sang trạng thái đang lưu và khóa thao tác gửi lặp. Trong DB transaction, kiểm tra kết quả theo UUID, xác thực danh mục, ghi khoản và cập nhật liên kết nháp nếu có. Đặt ràng buộc duy nhất trên ID. Khi nhận lại cùng lệnh sau một lần commit, trả kết quả đã ghi hoặc đã hoàn tác, kể cả khi UI chưa kịp hiển thị kết quả trước lúc tiến trình bị đóng.
3. Khi ghi lỗi, rollback, giữ nguyên dữ liệu, hiển thị cách thử lại và dùng lại UUID. Hai form mở độc lập sinh hai UUID, kể cả khi trùng tiền, ngày và ghi chú. **Ghi thêm khoản** luôn bắt đầu form mới.
4. **Hoàn tác** nhắm đúng ID vừa lưu, đánh dấu xóa mềm và để Flow cập nhật số liệu. Bấm lặp giữ nguyên kết quả. Nếu lỗi, giữ trạng thái đã lưu và báo để người dùng thử lại. Hoàn tác trên màn 12 dùng chung nghĩa xóa mềm với Lịch sử.

## 3. Màn nhập theo Figma

Đã đối chiếu nội dung trực tiếp trên các frame Sáng/Tối. Số tiền, giờ và ghi chú trong Figma là dữ liệu minh họa.

| Frame | Hành vi triển khai |
|---|---|
| **03 · Trang chủ** | Nút Thu hoặc Chi mở cùng form với đúng loại ban đầu. Xong hoặc đóng form quay về nơi mở. Giữ AppShell và menu hiện có của màn gốc. [Sáng](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=15-617) · [Tối](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=44-4088) |
| **06/07 · Ghi khoản** | Header, công tắc Chi/Thu, số tiền lớn, hai dòng **Danh mục** và **Ngày và ghi chú**, bàn phím số trong app có phím `000` và xóa, nút Lưu theo loại. Đổi loại giữ tiền, ngày và ghi chú; chọn lại danh mục đúng loại hoặc dùng mặc định đã duyệt. Lối chỉnh ngày và ghi chú mở từ đúng dòng trên form. [Chi sáng](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=12-505) · [Chi tối](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=36-2484) · [Thu sáng](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=12-598) · [Thu tối](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=36-2540) |
| **09 · Lỗi số tiền** | Trống hoặc 0 hiển thị lỗi ở cụm số tiền khi người dùng thử lưu. Giữ các trường còn lại. Số nhập lưu ở dạng nguyên, dấu tách nghìn thuộc phần hiển thị. Phím `000` nối ba chữ số khi giá trị kết quả hợp lệ. Lỗi vượt ngưỡng giữ giá trị trước đó và báo rõ. [Sáng](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=12-771) · [Tối](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=36-2596) |
| **10 · Chọn danh mục** | Lọc theo loại đang nhập, hỗ trợ tìm và thêm mới theo tên. Chọn xong quay lại đúng form, giữ nguyên tiền/ngày/ghi chú. Nếu danh mục bị ẩn trước lúc lưu, báo lỗi và mở đường chọn lại. [Sáng](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=14-378) · [Tối](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=18-3027) |
| **12 · Đã lưu** | Hiện sau khi Room commit, tóm tắt theo loại, số tiền có dấu khi hiển thị và đúng danh mục/ngày đã lưu. Xong quay về nơi mở. Ghi thêm mở form mới cùng loại. Hoàn tác quay về Trang chủ và báo kết quả sau khi Room cập nhật. [Sáng](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=14-512) · [Tối](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=36-2653) |

Tái dùng component và token Khôn hiện có. AppShell chịu trách nhiệm vùng an toàn, nội dung cách hai bên 16 dp và bắt đầu 12 dp dưới thanh trạng thái. Dùng chữ Be Vietnam Pro và vùng chạm mục tiêu 48 dp, gắn nhãn trợ năng cho phím xóa và nút đóng. Kiểm tra nút Lưu còn tiếp cận được khi chữ lớn hoặc bàn phím hệ thống mở để nhập ghi chú. Với form chưa sửa, Back đóng màn. Với form đã sửa, hiển thị **Giữ nháp / Bỏ / Tiếp tục nhập**. Khi chọn giữ, chỉ rời màn sau khi Room lưu thành công. [Design system trong repo](design-system.md) · [Quy tắc kiểm tra đầu vào](../../docs/uiux/VALIDATION_RULES.md).

## 4. Quyết định đã duyệt

| Quyết định | Cách triển khai |
|---|---|
| Ngày và giờ giao dịch | Lưu ngày nghiệp vụ và phút trong ngày theo giờ Việt Nam, mặc định lúc mở form và chỉnh trong **Ngày và ghi chú**. Ngày nghiệp vụ xác định kỳ báo cáo. |
| Giới hạn và mặc định | Tối đa **999.999.999.999đ**, ghi chú **200 ký tự**, cho chọn ngày hôm nay hoặc ngày trước. Mặc định **Chưa phân loại** cho Chi và **Thu nhập khác** cho Thu. |
| Mở lại nháp | Mỗi loại giữ tối đa một nháp. Khi mở form cùng loại, cho **Tiếp tục nháp** hoặc **Ghi mới**. Ghi mới giữ nháp cũ cho đến khi người dùng chủ động xác nhận thay nháp. |
| Trạng thái bổ sung | Dùng hộp thoại ngày/giờ/ghi chú, bảng chọn Thu cùng bố cục với Chi, lỗi lưu có Thử lại, Ghi thêm mở form mới cùng loại, Hoàn tác quay về Trang chủ kèm thông báo. |
| Dependency injection | Dùng Hilt để cấp Room, repository và ViewModel. |

## 5. Các gói triển khai và cách review

| Gói | Đầu ra để chủ dự án review |
|---|---|
| 1 · DEV-07, nền Room | Diff version catalog, schema và seed. Kiểm tra số dòng, loại danh mục, khóa ngoại và dữ liệu còn sau khi mở lại. Có thể review độc lập với UI. |
| 2 · DEV-08, nghiệp vụ lưu | Demo qua kiểm thử hành động ghi Thu/Chi, lỗi, giữ nháp, retry cùng ID và hoàn tác. Kiểm số dòng cùng kết quả đọc sau commit. |
| 3 · DEV-08, Compose và điều hướng | Bản cài debug mở từ Thu/Chi ở Trang chủ. Review lần lượt 06/07, 09, 10, 12 và Back trên A23. Dùng fixture giả trong preview và kiểm thử. |
| 4 · Nghiệm thu | Chạy bộ ca dưới đây trên cùng bản APK. Ghi kết quả F04 trước. Chạy lại Lịch sử và Báo cáo khi F11/F12 được nối với Room. |

## 6. Kịch bản kiểm thử Samsung A23 · Android 14

Kiểm tra trên máy tính đã qua `assembleDebug`, 3 unit test và `lintDebug` với 0 lỗi, 20 cảnh báo. Hai lượt review riêng đối chiếu nghiệp vụ và frame Figma. Qua review đã bổ sung xác nhận thay nháp, giữ trạng thái kết thúc của nháp đã bỏ và chỉnh cách hiển thị bảng chọn danh mục.

Trên **SM-A235F, Android 14**, lượt đầu khi màn hình khóa cho 3 test đạt và 8 test Compose không tìm thấy giao diện. Sau khi máy mở khóa, chạy lại AndroidJUnitRunner và **11/11 đạt**. Hai test Room kiểm chứng lưu đồng thời cùng UUID, khung ngày, hoàn tác, giữ nháp và xác nhận thay nháp. Test giao diện F04 kiểm chứng chặn số 0, lưu khoản chi 50.000đ, còn màn xác nhận sau khi tái tạo Activity và hoàn tác về Trang chủ. Các kịch bản thủ công bên dưới vẫn cần chạy riêng, gồm chế độ máy bay, ghi thu, đóng hẳn tiến trình và kiểm tra trực quan Sáng/Tối.

Emulator API 36 đạt 10/11, gồm toàn bộ test mới của F04. Test có sẵn cho thao tác Back từ màn Quét QR báo Espresso không có window focus, kể cả khi chạy riêng. Ca đó đạt trên A23.

### Kiểm thử lại sau khi chuyển sang MVI

- Gradle build thành công với `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest` và `lintDebug`. Có 5 unit test đạt. Lint có 0 lỗi và 29 cảnh báo.
- Cài đè hai APK bằng `adb install -r` trên **SM-A235F, Android 14**. AndroidJUnitRunner đạt **12/12**. Test Ghi Thu/Chi kiểm chứng chặn số 0, lưu và hoàn tác khoản chi, mở bộ chọn giờ native qua Route và giữ ghi chú chưa áp dụng khi tái tạo Activity.
- SHA-256 của Room schema v1 trước và sau đợt refactor giống nhau, `83B014B81272C94CBADBBE32D31A2E52634F856685A0E763EEACF5BCACDEA748`.

### Kiểm thử lại sau khi chia package

- Gradle build APK debug và APK kiểm thử thành công. Đạt 6/6 unit test, gồm ca kiểm tra tổng thu chi và khoảng tháng qua ngày 31/12. Lint có 0 lỗi và 29 cảnh báo.
- Cài đè APK trên **SM-A235F, Android 14**. AndroidJUnitRunner đạt **12/12**, gồm Ghi Thu/Chi, điều hướng, ghi đồng thời và giữ/thay nháp.
- Schema Room đi cùng tên package mới của lớp `LedgerDatabase`. Tệp v1 vẫn có cùng SHA-256 với bản trước. Đường dẫn `khon-ledger.db` và phiên bản Room giữ nguyên.

Khi có mã triển khai, mở project `Khon/` trong Android Studio, bật USB debugging, cắm A23, chấp nhận kết nối trên máy rồi chọn thiết bị để Run cấu hình debug. Có thể xuất APK bằng `.\gradlew.bat :app:assembleDebug` từ gốc repo Android và dùng APK debug ở `app/build/outputs/apk/debug/`. Ghi model/Android, commit hoặc mã build, phiên bản app, chế độ giao diện và kết quả từng ca. Dùng dữ liệu giả, ghi số dòng trước và sau hoặc xem đúng UUID trong Database Inspector khi màn đọc sổ còn tạm.

| Mã | Thực hiện trên A23 | Điều kiện đạt |
|---|---|---|
| A23-01 | Bật chế độ máy bay. Trang chủ → Chi → nhập **50.000đ**, chọn Ăn uống, ghi chú **Mẫu A23 chi**. Lưu rồi đóng/mở app. | Đã lưu khoản chi; Room có đúng một dòng loại Chi, tiền nguyên 50000, ghi chú và danh mục đúng. Vẫn đọc được sau mở lại. |
| A23-02 | Trang chủ → Thu → nhập **2.000.000đ** bằng phím `000`, chọn Lương, ghi bù hôm qua. | Hiện khoản thu. Ngày nghiệp vụ là hôm qua, mốc tạo là hôm nay. Khi Báo cáo đã nối, khoản thuộc kỳ của ngày đã chọn. |
| A23-03 | Thử lưu trống và 0 khi đã có ghi chú; thử phím xóa, số 0 đầu và giá trị sát/vượt ngưỡng đã duyệt. | Lỗi số tiền đúng vị trí, không mất ghi chú, không tạo dòng khi dữ liệu sai. |
| A23-04 | Tìm và thêm danh mục theo tên. Đổi Chi sang Thu sau khi đã chọn danh mục Chi. Dùng fixture danh mục ẩn. | Trình chọn theo đúng loại; không hiện mục ẩn; tiền, ngày và ghi chú còn nguyên. |
| A23-05 | Nhập dở, bấm Back rồi Giữ nháp. Đóng/mở app và mở lại nháp theo lối đã chốt. Thử Bỏ trên một nháp khác. | Khôi phục đúng nháp đã giữ. Nháp bị bỏ không xuất hiện lại. Cả hai đều chưa tăng số giao dịch hoặc tổng. |
| A23-06 | Chạm Lưu nhanh nhiều lần. Rời app hoặc đóng tiến trình quanh lúc ghi rồi mở lại. Sau đó Ghi thêm với cùng số tiền. | Lần đầu tối đa một khoản theo ID và đọc được kết quả đã commit. Lần ghi thêm tạo một ID riêng. Ghi riêng lần thử nào thực sự đóng được tiến trình. |
| A23-07 | Từ màn 12 bấm Hoàn tác hai lần, rồi kiểm tra Room hoặc màn đọc sổ đã nối. | Khoản vừa ghi bị xóa mềm đúng một lần; dòng cũ khác giữ nguyên. Nếu báo cáo đã nối, tổng giảm đúng giá trị giao dịch. |
| A23-08 | So các màn với frame ở Sáng/Tối/Theo máy, bật chữ lớn, thử xoay nếu thiết bị cho phép và đọc bằng TalkBack. | Mở đúng loại, văn bản dễ đọc, nút Lưu tiếp cận được, Back đúng, thao tác chưa gửi vẫn giữ khi tái tạo màn theo thiết kế. |

**Bộ tự động dự kiến.** Unit test cho tiền, đổi loại, ngày theo clock điều khiển và validation. Test Room cho seed, khóa ngoại, hai lần lưu cùng ID, rollback khi cập nhật nháp lỗi, mở lại DB, xóa mềm và phát Flow. Mô phỏng lỗi DB bằng fixture kiểm soát để thử lỗi lưu, retry và trường hợp commit đã thành công nhưng UI chưa nhận kết quả. Compose test cho đường vào, lỗi 0, nút Lưu đang xử lý, chọn danh mục và Back. Chạy `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`, rồi `.\gradlew.bat :app:connectedDebugAndroidTest` với A23 hoặc emulator. Ca migration chạy khi có thay đổi từ một schema đã phát hành hoặc bản dữ liệu thử cần giữ lại. [Kiểm chứng kỹ thuật Bước 4](../../docs/architecture/TECHNICAL_VALIDATION.md).

**Điều kiện đánh dấu F04 hoàn thành.** Kết quả Thu/Chi offline, giữ dữ liệu khi mở lại, chống ghi lặp, lỗi nhập và hoàn tác đạt trên bản cài xác định. Log nghiệm thu ghi rõ các ca đã chạy và các ca chờ F11/F12 hoặc thiết bị khác. A23 là máy nghiệm thu đầu tiên trong ma trận Android.
