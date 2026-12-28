# Quy ước triển khai Backend 01

**Luôn đọc tệp này trước mỗi lần triển khai hoặc tiếp tục một bước Bxx.** Sau đó đọc [AGENTS.md](../../../AGENTS.md), [index.md](index.md), [SRS 00](../../../../srs/00-contract.md), [SRS 01](../../../../srs/01-access.md) và bước liên quan. Kiểm tra lại mã, git status, migration mới nhất và [luồng refresh](../refresh-token/plan.md). Nếu trạng thái dự án thay đổi, chỉnh kế hoạch cho khớp trước khi sửa.

## Cách làm việc

```mermaid
flowchart LR
A[Đọc quy ước và SRS] --> B[Kiểm phụ thuộc]
B --> C[Đối chiếu mã và test hiện có]
C --> D[Viết test và triển khai]
D --> E{Đạt tiêu chí}
E -->|Chưa| D
E -->|Đạt| F[Cập nhật Bxx và index]
```

- TODO chưa làm, IN_PROGRESS đang làm, BLOCKED ghi rõ phụ thuộc và phần còn làm được, DONE khi đã có bằng chứng kiểm thử. Đồng bộ trạng thái trong Bxx và index, cập nhật tổng, ngày, người làm, lệnh test và PR nếu có. Không đánh dấu DONE vì đã có kế hoạch.
- Các đoạn code minh họa điểm tích hợp, có thể lược import, kiểu phụ và hàm trợ giúp. Dùng contract SRS cho tên JSON, mã lỗi, quyền và HTTP. Đề xuất kỹ thuật cần được đối chiếu khi chốt các điểm còn mở ở index.
- Thư mục chạy lệnh là backend/. Tên Java tương đối với src/main/java/vn/foffice/backend/. T/ là src/test/java/vn/foffice/backend/, R/ là src/main/resources/, M/ là R/db/migration/. Dấu ngoặc nhọn trong danh sách file liệt kê các tên cùng thư mục. V3–V6 là số dự kiến sau V2, đổi sang số trống liên tiếp nếu có migration mới.
- JDK 25, Gradle Wrapper, Spring Boot theo build.gradle. Giữ BackedApplication, Clock UTC, auditing, scheduling. Đặt service interface và repository tại gốc tính năng, controller/service impl trong impl/, DTO/MapStruct trong dto/. Dùng 4 khoảng trắng. Với MapStruct chỉ map field được phép. Không copy quyền, cờ, version, id hay audit từ input.

## Tích hợp bắt buộc

- DTO theo SRS. Đường dẫn tương đối dưới /api/meeting/v1 trừ /api/auth và /api/user. BaseResponse cho thành công, ProblemDetail cho lỗi. Tách @SecurityRequirements công khai khỏi endpoint Bearer. Cập nhật OpenAPI ngay khi thêm endpoint. Không dùng HTTP 200 cho lỗi. Hỗ trợ If-Match và Idempotency-Key đúng 00.
- Đọc [quy ước cookie hiện có](../refresh-token/fe-integration.md). Giữ Origin tin cậy, X-Auth-Request: 1 cho POST auth, cookie HttpOnly Secure SameSite=Strict Path=/api/auth. Không trả refresh token trong JSON. Phân biệt JWT hết hiệu lực 401 và cờ bắt buộc đổi trên phiên còn hợp lệ 403. Không bỏ qua kiểm cờ với ADMIN.
- Khóa nhất quán nếu có nhiều đối tượng trong một lệnh. Giành key sau kiểm quyền, rồi khóa quản trị toàn cục nếu cần, hợp đồng, user theo UUID tăng, membership, challenge hoặc refresh token, bản ghi mail. Kiểm lại quyền và điều kiện sau khóa. Nếu cần tra khóa ngoại, đọc ID trước rồi khóa và kiểm lại. Worker không giữ transaction suốt khi gửi mạng.
- Dùng một transaction manager cho JPA và JdbcClient, flush trước khi JDBC dùng FK mới. Không tin entity đang cache trước khóa. Dùng clock.instant() và zone tòa, thời hạn cuối loại trừ. Version Entity chống cập nhật đồng thời tách khỏi credentialVersion thu hồi phiên.
- Không lưu bí mật vào log, audit, exception, snapshot chống trùng, OpenAPI hay Git. Cấu hình qua môi trường. Không sao chép giá trị trong env-dev.properties. Dùng PasswordEncoder hiện có, không tự viết thuật toán mã hóa. Không đưa mã OTP hay mật khẩu tạm vào bảng thông báo đặt phòng.

## Kiểm thử và bàn giao

Trước test Spring kiểm tra DB và JWT trỏ môi trường test riêng. Chạy từ backend, thay tên lớp bằng test của bước.

```sh
./gradlew test --tests '*AuditorAwareImplTest' --tests '*RefreshTokenTest'
./gradlew test --tests '*AccessErrorTest'
./gradlew test
./gradlew build
```

Mỗi bước có ca thành công, lỗi validation, từ chối quyền, rollback hoặc cạnh tranh nếu ghi. Dùng JUnit Jupiter, AssertJ, MockMvc, PostgreSQL thật cho khóa và Flyway, test double cho mail. Dọn fixture và SecurityContext. Khi thay đổi contract cập nhật tài liệu tích hợp và kiểm client. Không thay migration đã chạy.
