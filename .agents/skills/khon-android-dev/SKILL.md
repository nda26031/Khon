---
name: khon-android-dev
description: Plan, implement, or review an Android feature for Khôn when the work spans more than one area. Use the specialized Khôn skills directly for focused UI, architecture, integration, or validation work.
---

# Phát triển Android cho Khôn

Xác định gốc repo Android từ thư mục chứa `settings.gradle.kts`, `gradlew.bat` và module `app`. Đọc [AGENTS.md](../../../AGENTS.md) và [hướng dẫn phát triển tính năng](../../../docs/feature-devguide.md). Giữ đúng phạm vi người dùng giao, từ lập kế hoạch, review đến triển khai hoặc chỉnh quy ước.

## Chọn hướng dẫn theo phần việc

Chỉ mở skill chuyên biệt khi phần việc hiện tại cần hướng dẫn của nhóm đó. Với tác vụ chỉ thuộc một nhóm, mở trực tiếp skill của nhóm tương ứng.

- [khon-uiux](../khon-uiux/SKILL.md) cho Figma, design tokens, typography, component, AppShell và điều hướng giao diện.
- [khon-architecture](../khon-architecture/SKILL.md) cho ranh giới tầng, state, DI, Room, DataStore và quy tắc dữ liệu.
- [khon-android-integrations](../khon-android-integrations/SKILL.md) cho QR, quyền Android, mở ngân hàng, ghi từ thông báo và điểm vào từ widget.
- [khon-android-validation](../khon-android-validation/SKILL.md) cho build, lint, kiểm thử và bằng chứng nghiệm thu thiết bị.

## Triển khai một luồng

1. Xác định mục tiêu, mã URD/backlog hoặc frame liên quan, dữ liệu thay đổi và điều kiện nghiệm thu. Khi chỉ có bản clone Android, ghi rõ nguồn ngoài repo còn thiếu nếu ảnh hưởng đến kết luận.
2. Tận dụng đường vào và lớp sẵn có. Thực hiện một luồng đủ nhỏ để review và kiểm tra. Nếu quyết định còn mở làm đổi hành vi quan trọng, giữ phần đó chờ xác nhận và tiếp tục phần độc lập được phép.
3. Chạy kiểm tra thường lệ theo `AGENTS.md`. Mở skill kiểm chứng khi cần chẩn đoán hoặc lập kết quả nghiệm thu chi tiết. Khi chỉ sửa tài liệu, kiểm tra liên kết và sự nhất quán với các quyết định đã chốt.

Đọc [Git Flow](../../../docs/git-flow.md) khi công việc liên quan Git và đối chiếu với trạng thái nhánh thực tế. Quyền commit, push, merge và phát hành do yêu cầu của người dùng quyết định. Theo AGENTS của repo Android, tài liệu cấp dự án và Drive là nguồn tham chiếu trong công việc dev.
