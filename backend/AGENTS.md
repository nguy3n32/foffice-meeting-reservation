# Hướng dẫn khi lên kế hoạch/plan
Luôn luôn đọc toàn bộ dự án trước khi lên kế hoạch, phân tích các code cũ để tận dụng, kết hợp, tách hoặc điều chỉnh lại các luồng phù hợp.

# Hướng dẫn đóng góp cho dự án

## Cấu trúc dự án

Điểm khởi chạy là `BackedApplication.java` trong `src/main/java/vn/foffice/backend/`. Tổ chức mã theo tính năng như `auth/` và `users/`.

- Đặt interface của service và repository ở gốc mỗi tính năng.
- Đặt controller và lớp triển khai service trong `impl/`, DTO và mapper của MapStruct trong `dto/`.
- Dùng `abstraction/` cho các kiểu cơ sở dùng chung, `common/` cho hằng số và enum, `config/` cho bảo mật, ghi nhận người thao tác và xử lý ngoại lệ.

## Biên dịch, kiểm thử và chạy ứng dụng

Dùng JDK 25 và chạy Gradle Wrapper tại thư mục gốc.

- `./gradlew bootRun` chạy API trên máy phát triển.
- `./gradlew test` chạy toàn bộ kiểm thử JUnit.
- `./gradlew test --tests '*AuditorAwareImplTest'` chỉ chạy lớp `AuditorAwareImplTest`.
- `./gradlew build` biên dịch, kiểm tra và đóng gói ứng dụng vào `build/libs/`.

## Cấu hình và cập nhật cơ sở dữ liệu

Trước khi chạy API hoặc kiểm thử có khởi tạo Spring context, kiểm tra cấu hình PostgreSQL và JWT trong `src/main/resources/env-dev.properties`. Dùng biến môi trường cho `DB_PASSWORD` và `JWT_SECRET`. Không đưa thông tin đăng nhập thật vào Git.

Thêm migration Flyway vào `src/main/resources/db/migration/`. Dùng số phiên bản kế tiếp và hai dấu gạch dưới, ví dụ `V2__create_rooms.sql`. Giữ nguyên các migration đã áp dụng.

## Quy ước viết mã Java

Thụt lề bằng 4 dấu cách. Dùng PascalCase cho tên kiểu và camelCase cho tên trường, phương thức. Đặt tên theo mẫu `IUserService`, `UserServiceImpl`, `UserReqDto` và `UserResDto`. Gradle chưa cấu hình formatter hoặc linter riêng.

## Kiểm thử

Dùng JUnit Jupiter và AssertJ. Tổ chức `src/test/java/` theo cấu trúc package của mã nguồn. Đặt tên lớp theo mẫu `*Test` và tên phương thức theo hành vi cần kiểm tra, như `usesJwtSubject`.

Nếu thay đổi `SecurityContext`, hãy xóa ngữ cảnh sau mỗi kiểm thử. Khi sửa phân quyền, kiểm tra cả trường hợp được phép và bị từ chối. Gradle chưa quy định độ bao phủ tối thiểu.

## Commit và pull request

Theo lịch sử Git, viết tiêu đề commit ngắn gọn bằng chữ thường, bắt đầu bằng động từ, như `implement user role and permission`.

Trong pull request, mô tả thay đổi, liên kết issue và ghi lệnh kiểm thử cùng kết quả. Nêu các migration, thay đổi cấu hình và quyền truy cập API bị ảnh hưởng.
