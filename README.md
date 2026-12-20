# Khôn – Quản lí chi tiêu

Project Android của Khôn, xây bằng Kotlin và Jetpack Compose. Bản debug đầu tiên đã build thành công và chủ dự án xác nhận chạy được trên Samsung A23. Bản này là màn mẫu Compose để kiểm tra quy trình phát triển. Luồng ghi Thu/Chi là mốc chức năng tiếp theo.

## Mở project và chạy app

1. Trong Android Studio, chọn **Open** và mở thư mục `Khon/` chứa `settings.gradle.kts`. Chờ Gradle Sync hoàn tất.
2. Dùng Android SDK và Gradle JDK đã cấu hình trong Android Studio. Gradle Wrapper hiện tại dùng Gradle 9.6.0 và cấu hình Gradle daemon yêu cầu JDK 25.
3. Chọn thiết bị Android hoặc emulator rồi bấm **Run**. Trên điện thoại thật, bật USB debugging và chấp nhận kết nối nếu có hộp thoại. Samsung A23 là một máy thử đã chạy được. Phạm vi thiết bị hỗ trợ sẽ được chốt bằng ma trận tương thích.

Các lệnh dưới đây chạy trong thư mục `Khon/` trên PowerShell:

```powershell
# Tạo APK debug.
.\gradlew.bat :app:assembleDebug

# Kiểm tra tĩnh và chạy unit test.
.\gradlew.bat :app:lintDebug :app:testDebugUnitTest

# Cài APK debug khi có một thiết bị hoặc emulator đã kết nối.
.\gradlew.bat :app:installDebug
```

APK debug ở `app/build/outputs/apk/debug/app-debug.apk`. Nếu máy có nhiều thiết bị, chọn đúng đích trong Android Studio. Nếu terminal dùng sai Java, kiểm tra bằng `.\gradlew.bat --version` và dùng JDK phù hợp với cấu hình dự án. Các bước tạo AAB đã ký và phát hành nằm trong cẩm nang dự án.

## Cấu hình và vị trí tệp

| Hạng mục | Hiện tại |
|---|---|
| Application ID | `com.khonsaving`, theo project hiện tại |
| Android SDK | minSdk 24, compileSdk và targetSdk 37 trong bản debug hiện tại. Mức hỗ trợ Android chính thức còn chờ thử. |
| Module | `app/` |
| Điểm vào giao diện | `app/src/main/java/com/khonsaving/MainActivity.kt` |
| Theme Compose | `app/src/main/java/com/khonsaving/ui/theme/` |
| Phiên bản thư viện | `gradle/libs.versions.toml` |
| Kiểm thử | `app/src/test/` và `app/src/androidTest/` |

## Phát triển Phase 1

[Kiến trúc Android](docs/architecture.md) đã được duyệt. Xem [Coding Convention](docs/coding-convention.md) và [Feature Development Guide](docs/feature-devguide.md) khi chuẩn bị triển khai. [Git Flow](docs/git-flow.md) còn chờ duyệt. Mã tính năng sẽ bắt đầu khi có yêu cầu triển khai.

Repository GitHub chứa project Android và tài liệu dev trong `Khon/`. Các liên kết đến `../docs/` hoặc tài liệu cấp dự án bên dưới dùng trong workspace đầy đủ trên máy phát triển.

Mốc chức năng đầu tiên là **ghi Thu/Chi → lưu trên máy → tìm trong Lịch sử → xem tổng ở Báo cáo**. Trước hết, xây nền lưu trữ và dữ liệu mẫu theo kiến trúc. Ca thử đầu là ghi **50.000đ**, lưu, đóng rồi mở lại app và kiểm tra khoản vẫn còn. Phase 1 dùng sổ cục bộ, không cần tài khoản.

- [Kế hoạch phát triển Bước 6](../docs/06-build-app/DEVELOPMENT_PLAN.md) và [hướng dẫn triển khai Phase 1](../docs/06-build-app/PHASE_1_BUILD.md).
- [Cẩm nang build, APK và AAB](../docs/06-build-app/BUILD_GUIDE.md).
- [Kiến trúc Android](../docs/architecture/ARCHITECTURE.md), [mô hình dữ liệu](../docs/architecture/DATA_MODEL.md) và [yêu cầu người dùng](../docs/URD.md).
- [Quy ước làm việc trong mã Android](AGENTS.md).
