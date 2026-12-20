# Khôn — Git Flow

Bản 0.1 · Đề xuất để duyệt. Dùng một nhánh chính và các nhánh ngắn theo hạng mục để một người có thể tự review cùng AI. Workspace hiện chưa có repository Git được nhận diện. Tài liệu này đặt quy trình dự kiến cho lúc khởi tạo repo.

## 1. Phạm vi repository

Đề xuất đặt repo dev tại **`Khon/`**, cùng cấp với Gradle Wrapper, `README.md` và `AGENTS.md`. Xác nhận phạm vi này trước khi khởi tạo. Theo dõi source, Gradle Wrapper, version catalog, tài liệu dev trong `Khon/docs/` và schema đã xuất. Tài liệu ngoài `Khon/` dùng để tham chiếu từ workspace. Loại khỏi repo build outputs, cache, `local.properties`, khóa ký, mật khẩu, tệp cấu hình riêng của máy và mẫu tài chính thật. Ảnh xuất hoặc file lớn chỉ đưa vào repo khi dự án cần quản lý chúng cùng code.

## 2. Nhánh và commit

| Dùng khi | Nhánh hoặc tag ví dụ |
|---|---|
| Trạng thái đã review | `main` |
| Thêm tính năng | `feature/f04-manual-entry` |
| Sửa lỗi | `fix/f06-duplicate-confirmation` |
| Tài liệu, công cụ | `docs/android-dev-guide`, `chore/debug-build-checks` |
| Bản nghiệm thu | Tag theo phiên bản đã chọn, ghi cùng versionCode/commit trong biên bản build |

Tên nhánh dùng chữ thường, dấu gạch nối và mã backlog nếu có. Mỗi nhánh giải quyết một việc có thể kiểm chứng. Đề xuất format commit `type(scope): mô tả`, ví dụ `feat(entry): lưu khoản chi cục bộ` hoặc `docs(android): thêm quy ước phát triển`. Gom các thay đổi có cùng lý do, để các sửa đổi độc lập ở commit khác.

## 3. Một vòng review

1. Từ `main` đã cập nhật, tạo nhánh công việc. Ghi mã backlog và phạm vi dự kiến. Xem trạng thái workspace trước để giữ phần thay đổi của người dùng.
2. Làm phần việc trên nhánh. Xem diff trước khi commit và tránh đưa file sinh ra khi build, cấu hình IDE cá nhân hoặc dữ liệu thật vào commit.
3. Chạy kiểm tra trong [Feature Development Guide](feature-devguide.md). Ghi lệnh, kết quả, thiết bị và thao tác để chủ dự án tự thử. UI có thể kèm ảnh dùng dữ liệu giả khi giúp review.
4. Nếu dùng GitHub, mở PR từ nhánh việc vào `main`, có thể mở draft khi đang làm. Chủ dự án xem diff và kết quả rồi quyết định merge. Khi chỉ làm local, review diff và soạn cùng một bản ghi kiểm tra trước khi nhập vào `main`. [Tạo pull request](https://docs.github.com/en/pull-requests/how-tos/create-pull-requests/creating-a-pull-request).
5. Đề xuất squash khi các commit nháp cùng phục vụ một thay đổi. Giữ lịch sử riêng khi nó giúp giải thích migration hoặc các bước độc lập. Sau khi merge, cập nhật backlog và đóng nhánh công việc theo quy trình repo.

## 4. Phát hành và sửa lỗi

Gắn tag cho commit đã tạo bundle được nghiệm thu và giữ liên hệ với versionName/versionCode, chữ ký và bằng chứng kiểm thử. Với lỗi cần sửa trên phiên bản đã phát hành, tạo nhánh từ commit hoặc tag bản đó nếu `main` đã đi xa, sau đó đưa bản sửa về `main` bằng PR hoặc review local. Quyết định công khai và các thao tác trên remote do chủ dự án kiểm soát theo [hướng dẫn Production](../../docs/06-build-app/PLAY_PRODUCTION_GUIDE.md).
