# B11 · Hồi quy, OpenAPI và triển khai

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B07](B07-quen-mat-khau.md), [B10](B10-tai-khoan-hop-dong.md)
- **Phạm vi** Toàn bộ 01 và 00

## Quan hệ bước

```mermaid
flowchart LR
B07 --> B11
B10 --> B11
```

## Tệp thực tế

T/access/AccessJourneyTest.java, T/access/AccessConcurrencyTest.java, T/config/AccessErrorTest.java, config/OpenApiConfiguration.java, ../refresh-token/fe-integration.md.

Kiểm tra bằng 30 test và smoke test nội bộ. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo T/access/{AccessJourneyTest,AccessConcurrencyTest,AccessOpenApiTest}.java. Rà config/OpenApiConfiguration.java, auth/IAuthContract.java và các interface HTTP mới. Cập nhật ../refresh-token/fe-integration.md tương đối thư mục kế hoạch khi đổi contract. Ghi bằng chứng vào index.md.

## Trình tự thực hiện

1. Dựng DB PostgreSQL test riêng với Flyway, Clock cố định, hai tòa, hai hợp đồng chung hồ sơ, năm vai trò, mail giả. Dùng MockMvc đi qua filter thật. Không dùng DB dev hoặc gửi thư ngoài. Kiểm OpenAPI tại /v3/api-docs gồm oneOf login, cookies, headers, public security rỗng và bearer-jwt cho đổi chủ động.
2. Journey A đăng ký → login → /me → đổi chủ động → login lại. B tạo qua hợp đồng → đọc mail giả → login giới hạn → đổi → /me → kiểm scope. C quên mật khẩu khi hai thiết bị online → OTP → nhận mật khẩu tạm → hoàn tất B06. D link khách cũ và đổi quyền khi đang có JWT.
3. Dùng CyclicBarrier và transaction riêng như RefreshTokenTest. Đua cấp lại/đổi, refresh/reset, hai OTP confirm, hai admin tự khóa, hai lệnh trùng. Assert cả HTTP, số bản ghi commit, trạng thái phiên và số mail. Xóa SecurityContext và fixture sau test.
4. Chạy ./gradlew test rồi ./gradlew build. Đối chiếu AC với kết quả và JSON contract. Kiểm migration nâng từ V2, cấu hình khóa, TTL, SMTP, giới hạn và CORS trên staging. Rà log lỗi không chứa bí mật.
5. Triển khai đồng bộ client hiểu changePassword, thay đổi /api/user và JWT uid/cv. Tránh chạy lẫn node cũ bỏ qua cờ. Smoke test cả 4 hành trình. Nếu lỗi dừng traffic ghi và worker, giữ schema cùng trạng thái thu hồi, chỉ phục hồi phiên bản vẫn kiểm cờ và cv, sửa tiến bằng migration mới.

## Luồng xử lý

```mermaid
flowchart TD
A[Migration và fixture] --> B[MockMvc và OpenAPI]
B --> C[Đua giao dịch] --> D[Gradle build]
D --> E{Đủ AC}
E -->|Có| F[Staging và smoke test]
E -->|Không| G[Trả về bước lỗi]
```

## Mẫu triển khai

```java
mvc.perform(get("/api/meeting/v1/me")
        .header("Authorization", "Bearer " + validTokenWithFlag))
    .andExpect(status().isForbidden())
    .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
```

## Kiểm tra và hoàn tất

- [x] Đính kèm kết quả build, danh sách endpoint, ca âm và đồng thời, log đã che bí mật. Không chuyển DONE nếu mới kiểm happy path hoặc mới chạy unit test.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
