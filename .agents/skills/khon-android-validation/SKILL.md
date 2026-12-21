---
name: khon-android-validation
description: Use when building, diagnosing lint or test failures, or verifying Khôn Android behavior is a primary deliverable. Routine checks after an edit are covered by AGENTS.md.
---

# Kiểm chứng Android cho Khôn

Dùng [AGENTS.md](../../../AGENTS.md) và [hướng dẫn phát triển tính năng](../../../docs/feature-devguide.md). Chọn ca theo rủi ro thay đổi và theo [ca kiểm chứng kỹ thuật](../../../../docs/architecture/TECHNICAL_VALIDATION.md) khi workspace đầy đủ có sẵn.

- Với thay đổi mã hoặc cấu hình build, chạy `.\gradlew.bat :app:assembleDebug` từ gốc repo Android. Chạy lint, unit test hoặc test thiết bị phù hợp với phần thay đổi.
- Với UI và điều hướng, kiểm tra trạng thái liên quan, Back, đổi tab, khôi phục trạng thái và khoảng cách với thanh hệ thống khi có thay đổi tương ứng. Với dữ liệu, ưu tiên ghi lặp, đóng/mở lại, đổi kỳ, migration hoặc phục hồi lỗi theo luồng đang sửa.
- Với thiết bị, ghi model, Android, build và phiên bản app đích nếu có. Samsung A23 Android 14 là máy thử đầu tiên. Dùng trạng thái **Chưa thử** cho phần còn thiếu thiết bị hoặc dữ liệu mẫu.
- Khi bàn giao, ghi lệnh đã chạy, kết quả thực tế, ca còn chờ và cách chạy lại. Phân biệt build thành công với hành vi đã được thử trên thiết bị.
