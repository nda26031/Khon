# Component Compose của Khôn

Các component dùng chung nằm trong package `com.khonsaving.designsystem`. Đặt chúng trong `KhonTheme` để lấy đúng màu và kiểu chữ ở chế độ Sáng, Tối và Theo máy. Thiết kế tham chiếu nằm ở [Figma · 02 Components](https://www.figma.com/design/r1urSxQxqKHZr0AttVcQ8p/Untitled?node-id=7-143).

| Component | Biến thể và cách dùng |
|---|---|
| `KhonIcon` | 47 biểu tượng từ `KhonGlyph`. Truyền mô tả cho icon mang thông tin và dùng `null` khi biểu tượng đi kèm nhãn chữ. |
| `KhonLogo` | `Color` theo chế độ giao diện và `OnHero` trên nền xanh. |
| `KhonButton` | Primary, Accent, Secondary, Outline và Danger. Mỗi kiểu hỗ trợ trạng thái mặc định và vô hiệu hóa qua `enabled`. |
| `KhonChip`, `KhonToggle` | Chip nhận `selected`. Công tắc nhận `checked` và phát trạng thái mới qua callback. |
| `KhonListRow` | Có thể thay icon và hiển thị mô tả, giá trị, mũi tên hoặc hành động khi bấm. |
| `KhonTextField` | Viền theo trạng thái mặc định, focus và lỗi. Truyền `errorMessage` để hiển thị và thông báo lỗi qua trợ năng. |
| `KhonStatusTag`, `KhonBanner` | Tag có Warning, Success, Danger và Neutral. Banner có Info, Warning và Danger. |
| `KhonBankRow` | Ký hiệu, tên, nhãn tùy chọn “Chỉ mở app”, nhãn “Mặc định” và công tắc. Tính năng quyết định trạng thái mặc định và cung cấp callback tương ứng. |
| `KhonText` | Chữ hiển thị dùng các kiểu `KhonType` của Foundations, từ Display đến Caption. Chọn màu theo vai trò nội dung, có thể căn chữ và giới hạn số dòng. |
| `KhonTextAction` | Nhãn chữ có callback, dùng `Small` (Label S) cho “Xem tất cả” hoặc `Large` (Label L) cho “Xong”, “Quên mật khẩu?” và các lời dẫn chuyển màn. Hỗ trợ `enabled` và vùng chạm tối thiểu 48 dp. |
| `KhonBottomBar` | Dùng menu trong package `navigation`. Truyền `selectedTab = null` để hiện tất cả tab ở trạng thái chưa chọn. |

Mở `KhonComponentsPreview.kt` trong Android Studio để xem component ở chế độ Sáng và Tối. Dùng chế độ Interactive của preview để đưa trường nhập vào trạng thái focus.

Chạy `.gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`. Trên emulator, `KhonComponentsTest` kiểm tra công tắc ngân hàng, thao tác đặt mặc định, nút tắt và trạng thái menu chưa chọn.
