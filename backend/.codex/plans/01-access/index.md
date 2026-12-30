# Backend 01 · Tài khoản và phân quyền

**11/11 bước đã triển khai và kiểm tra cục bộ.** Chưa phát hành lên môi trường bên ngoài. Đọc [convention.md](convention.md) trước mỗi bước, sau đó mở tệp Bxx tương ứng. Nguồn [SRS 01](../../../../srs/01-access.md), [contract chung](../../../../srs/00-contract.md), [hợp đồng thuê](../../../../srs/05-credits.md).

## Tiến độ

|Bước|Đầu việc|Cần hoàn thành trước|Trạng thái|Người làm, PR, test hoặc vướng mắc|
|---|---|---|---|---|
|[B01](B01-nen-tang.md)|Hợp đồng HTTP, lỗi và kiểm thử nền|Không|DONE|Codex · AccessErrorTest, AccessJourneyTest|
|[B02](B02-du-lieu.md)|Mô hình PostgreSQL và migration|[B01](B01-nen-tang.md)|DONE|Codex · Flyway V2 → V6 và DB trống|
|[B03](B03-lenh-va-audit.md)|Giao dịch, chống trùng và audit|[B02](B02-du-lieu.md)|DONE|Codex · AccessConcurrencyTest, KEY_REUSED và rollback JAR|
|[B04](B04-mat-khau-email.md)|Cấp mật khẩu, token và chuyển thư|[B03](B03-lenh-va-audit.md)|DONE|Codex · SMTP loopback và failedDeliveryCanOnlyBeReissuedOnce|
|[B05](B05-xac-thuc.md)|Đăng nhập, refresh và chặn quyền toàn hệ thống|[B04](B04-mat-khau-email.md)|DONE|Codex · RefreshTokenTest, LoginGate qua AccessJourneyTest|
|[B06](B06-doi-mat-khau.md)|Đổi bắt buộc và đổi chủ động|[B05](B05-xac-thuc.md)|DONE|Codex · AccessJourneyTest, onlyOneChangeConsumesTheToken|
|[B07](B07-quen-mat-khau.md)|Quên mật khẩu và xác minh OTP|[B06](B06-doi-mat-khau.md)|DONE|Codex · OTP đồng thời và SMTP loopback|
|[B08](B08-pham-vi.md)|Ngữ cảnh tòa nhà và hợp đồng|[B05](B05-xac-thuc.md)|DONE|Codex · registrationAndExistingCustomerScope, managerCreatesAndLinksWithinBuilding|
|[B09](B09-quan-tri.md)|Đăng ký, tra cứu và quản trị quyền|[B08](B08-pham-vi.md)|DONE|Codex · Admin, LAST_ADMIN và đăng ký đồng thời|
|[B10](B10-tai-khoan-hop-dong.md)|Tạo, liên kết và cấp lại theo hợp đồng|[B09](B09-quan-tri.md)|DONE|Codex · Member, gửi lại và rollback JAR|
|[B11](B11-nghiem-thu.md)|Hồi quy, OpenAPI và triển khai|[B07](B07-quen-mat-khau.md), [B10](B10-tai-khoan-hop-dong.md)|DONE|Codex · 39 test và smoke test nội bộ|

## Quan hệ phụ thuộc

```mermaid
flowchart LR
B01["B01 Hợp đồng HTTP, lỗi và kiểm thử nền"]
B02["B02 Mô hình PostgreSQL và migration"]
B03["B03 Giao dịch, chống trùng và audit"]
B04["B04 Cấp mật khẩu, token và chuyển thư"]
B05["B05 Đăng nhập, refresh và chặn quyền toàn hệ thống"]
B06["B06 Đổi bắt buộc và đổi chủ động"]
B07["B07 Quên mật khẩu và xác minh OTP"]
B08["B08 Ngữ cảnh tòa nhà và hợp đồng"]
B09["B09 Đăng ký, tra cứu và quản trị quyền"]
B10["B10 Tạo, liên kết và cấp lại theo hợp đồng"]
B11["B11 Hồi quy, OpenAPI và triển khai"]
B01 --> B02
B02 --> B03
B03 --> B04
B04 --> B05
B05 --> B06
B06 --> B07
B05 --> B08
B08 --> B09
B09 --> B10
B07 --> B11
B10 --> B11
```

Sau B05 có thể tách hai nhánh. Phối hợp thay đổi SecurityConfig.java giữa B06, B07 và B09. B11 chạy sau khi ghép cả hai nhánh. Không phát hành các bước trung gian thiếu kiểm soát truy cập.

## Luồng cấp tài khoản và sử dụng

```mermaid
sequenceDiagram
    actor Staff as ADMIN hoặc MANAGER
    participant API as B08 và B10
    participant DB as PostgreSQL
    participant Mail as B04
    actor User as Khách
    participant Auth as B05 và B06
    Staff->>API: Chọn hợp đồng và gửi If-Match
    API->>DB: Kiểm quyền và khóa hợp đồng
    alt Tạo mới
        API->>DB: Commit user, member, audit, mail
        API-->>Staff: 201 LINKED và changePassword true
        Mail->>User: Mật khẩu tạm sau commit
        User->>Auth: Đăng nhập bằng mật khẩu tạm
        Auth-->>User: Chỉ changeToken
        User->>Auth: Đổi mật khẩu bắt buộc
        Auth->>DB: Tắt cờ và vô hiệu phiên cũ
    else Liên kết
        API->>DB: Chỉ thêm membership và audit
        API-->>Staff: 201 giữ nguyên thông tin xác thực
    end
    User->>Auth: Đăng nhập bằng mật khẩu riêng
    Auth-->>User: JWT và cookie nếu cờ tắt
    User->>API: GET /me
    API-->>User: Quyền hiện hành theo tòa
```

## Đổi và khôi phục mật khẩu

```mermaid
flowchart TD
A[Đã đăng nhập] --> B[B06 kiểm mật khẩu hiện tại]
B --> C[Đặt mật khẩu riêng và thu hồi phiên]
D[Quên mật khẩu] --> E[B07 gửi mã nếu đủ điều kiện]
E --> F{OTP hợp lệ}
F -->|Không| G[Giữ nguyên tài khoản]
F -->|Có| H[B04 cấp mật khẩu tạm và bật cờ]
H --> I[B05 chỉ cấp changeToken]
I --> J[B06 đổi bắt buộc] --> C
C --> K[Đăng nhập lại]
```

## Điểm cần phối hợp

- B02 và B08 cần thống nhất quyền sở hữu bảng tòa nhà, tenant, contract với 05. 02 cung cấp tình trạng mở bán, 06 cung cấp quan hệ khách ngoài với tòa. Chưa có các module đó trong backend.
- B04 và B07 cần cấu hình dịch vụ mail, chính sách mật khẩu, OTP và giới hạn gửi. Mật khẩu tạm qua email và changeToken đã được duyệt. OTP trước khi cấp lại là đề xuất trong ACCT-04.
- B09 cần chốt biểu diễn ADMIN toàn hệ thống trong grants theo tòa và tương thích client POST /api/user. Không tự gán quyền từ dữ liệu FE.
- Không triển khai quản lý giờ, đặt phòng, UI hoặc hệ thống mẫu thư đặt phòng trong phạm vi này.

## Bàn giao backend ngày 28/12/2026

Bằng chứng bên dưới áp dụng cho môi trường kiểm thử cục bộ. Chưa đưa lên staging hay production. Mã kiểm thử nằm ở T/access/AccessJourneyTest.java, T/access/AccessConcurrencyTest.java, T/config/AccessErrorTest.java cùng các test có sẵn. Tên tệp thực tế theo bảng ở từng bước. Một số DTO cùng tính năng được gom trong lớp chứa record, validation đặt tại controller/service, không tạo interface chỉ để lặp lại mapping HTTP.

### Chạy ứng dụng

1. Dùng JDK 25 và PostgreSQL riêng, đặt DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD, JWT_SECRET, ADMIN_USERNAME, ADMIN_PASSWORD qua môi trường. Không chia sẻ tệp cấu hình dev. Flyway chạy V1–V6 trên DB trống hoặc V3–V6 khi nâng từ V2. Kiểm tra tài khoản chưa có role và trùng username/email sau chuẩn hóa trước khi nâng.
2. Bắt buộc cấu hình ACCESS_KEY là 32 byte ngẫu nhiên mã hóa Base64. Tạo một lần bằng `openssl rand -base64 32`, lưu trong kho bí mật, dùng cùng giá trị trên mọi node và các lần khởi động. Không thay khóa tùy tiện khi còn thư chờ hoặc yêu cầu đang xử lý. Gradle tạo khóa riêng cho test. Khi phát triển cục bộ, có thể dùng tệp backend/access-local.properties đã loại khỏi Git. Chạy lệnh sau từ backend/ đúng một lần nếu chưa có khóa. Biến môi trường ACCESS_KEY được ưu tiên. Khi đã có khóa cũ, dùng lại khóa đó.

   ```sh
   (umask 077 && set -C && printf 'access.key=%s\n' "$(openssl rand -base64 32)" > access-local.properties)
   ```

3. Cấu hình SMTP bằng biến môi trường hoặc thêm các dòng sau vào `backend/access-local.properties` đã được Git bỏ qua. Giữ nguyên dòng `access.key` hiện tại. Không đưa mật khẩu thật vào `env-dev.properties` vì tệp này được theo dõi và đóng gói cùng ứng dụng.

   ```properties
   SMTP_HOST=smtp.example.org
   SMTP_PORT=587
   SMTP_USERNAME=sender@example.org
   SMTP_PASSWORD=<mat-khau-ung-dung>
   SMTP_FROM=sender@example.org
   ```

   Không có host thì worker không gửi và thư giữ QUEUED. Nếu bỏ SMTP_FROM, ứng dụng dùng địa chỉ SMTP_USERNAME. SMTP_AUTH và SMTP_STARTTLS mặc định true. Với TLS trực tiếp trên cổng 465, đặt SMTP_PORT=465, SMTP_SSL=true và SMTP_STARTTLS=false. Tên Spring sẵn có SPRING_MAIL_HOST, SPRING_MAIL_PORT, SPRING_MAIL_USERNAME, SPRING_MAIL_PASSWORD và ACCESS_FROM vẫn dùng được. Kiểm tra gửi thử trước khi mở đăng ký khách thuê.

4. Đặt AUTH_ALLOWED_ORIGINS theo FE. Chạy `./gradlew bootRun`, kiểm tra /v3/api-docs. Các cấu hình access.* trong AccessProperties có giá trị ban đầu cho môi trường tích hợp. OTP 6 chữ số, hạn 300 giây, tối đa 5 lần thử, chờ gửi lại 60 giây, giới hạn IP 30 lần mỗi cửa sổ, changeToken 600 giây, mật khẩu tối thiểu 12 ký tự và tối đa 72 byte UTF-8. Duyệt lại các ngưỡng trước vận hành.
5. Triển khai FE theo [hướng dẫn phiên](../refresh-token/fe-integration.md). Không chạy song song node cũ thiếu kiểm tra phiên. Không phục hồi bản cũ làm mất hiệu lực chặn truy cập. Chưa có 02 thì ISaleCatalog trả tập rỗng. Chưa có 06 thì tra cứu của nhân viên giới hạn theo liên kết hợp đồng hoặc grant. Không có dữ liệu tòa và hợp đồng mẫu trong migration.

### Đối chiếu API

|Nhóm|Đường dẫn|
|---|---|
|Phiên, tiền tố /api/auth|POST /login, /refresh-token, /logout, /change-initial-password, /change-password, /forgot-password, /forgot-password/confirm|
|Tài khoản, tiền tố /api/meeting/v1|POST /registrations, GET /me, GET /accounts, PUT /accounts/{id}|
|Hợp đồng, cùng tiền tố|GET /account-contracts, GET /contracts/{id}/account-context, GET và POST /contracts/{id}/accounts|
|Thành viên, cùng tiền tố|POST /contracts/{id}/accounts/link, POST /contracts/{id}/accounts/{memberId}/reissue-password|
|API cũ|POST /api/user|

### Kết quả kiểm tra

- `./gradlew --offline test` trước sửa qua 13 test. Chạy lại sau migration trên DB đã có V2 và sau thay đổi đăng nhập. Test từng nhóm bằng `./gradlew --offline test --tests '*AccessJourneyTest'` và `./gradlew --offline test --tests '*AccessConcurrencyTest'`.
- `./gradlew --offline clean build` thành công trên DB trống và bản nâng cấp. Lần cuối 39 test, 0 lỗi, 0 bỏ qua. Báo cáo sinh ở backend/build/reports/tests/test/index.html. Kiểm OpenAPI oneOf, 202, If-Match và Idempotency-Key.
- Kiểm tra riêng bằng JAR, PostgreSQL và SMTP loopback. Đã đi từ đăng ký đến nhận mã, cấp mật khẩu tạm, đổi bắt buộc, đăng nhập và GET /me. Không gửi thư ra Internet.
- Trên DB kiểm thử riêng, ép INSERT hàng đợi lỗi cho kết quả 0 user mới và 0 member mới. Khi chạy đồng thời, cấp lại và đổi bắt buộc trả 409/200. Refresh và đổi chủ động cùng trả 200 với số refresh token hoạt động cuối cùng bằng 0. Hai ADMIN cùng tự khóa trả 409/200, còn một ADMIN. Các phép thử JAR này là kiểm tra thủ công bổ sung ngoài Gradle.
- Kiểm thử migration riêng bằng dữ liệu V2 giả lập có sẵn hash, cờ bắt buộc đổi, role và refresh token. Sau V3–V6 các giá trị được giữ nguyên, FK từ chối hợp đồng tham chiếu hồ sơ khác tòa.
- Báo cáo cuối có 22 ca AccessJourneyTest, 3 ca AccessConcurrencyTest, 1 ca AccessErrorTest và 13 ca hồi quy cũ. Đã kiểm thử tranh chấp giữa đăng nhập mật khẩu cũ và đổi mật khẩu, gửi thư với hai worker, giới hạn yêu cầu, mã hết hạn và chống trùng theo actor.
- Thử chặn ghi thư TEMP_RECOVERY trong DB riêng. Giao dịch rollback giữ nguyên cờ, phiên bản và OTP chưa tiêu thụ. Sau khi bỏ lỗi thử nghiệm, cùng mã hoàn thành khôi phục và đăng nhập.
