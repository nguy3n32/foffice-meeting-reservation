# Backend 01 · Tài khoản và phân quyền

**0/11 bước hoàn tất.** Đây là kế hoạch triển khai. Đọc [convention.md](convention.md) trước mỗi bước, sau đó mở tệp Bxx tương ứng. Nguồn [SRS 01](../../../../srs/01-access.md), [contract chung](../../../../srs/00-contract.md), [hợp đồng thuê](../../../../srs/05-credits.md).

## Tiến độ

|Bước|Đầu việc|Cần hoàn thành trước|Trạng thái|Người làm, PR, test hoặc vướng mắc|
|---|---|---|---|---|
|[B01](B01-nen-tang.md)|Hợp đồng HTTP, lỗi và kiểm thử nền|Không|TODO|—|
|[B02](B02-du-lieu.md)|Mô hình PostgreSQL và migration|[B01](B01-nen-tang.md)|TODO|—|
|[B03](B03-lenh-va-audit.md)|Giao dịch, chống trùng và audit|[B02](B02-du-lieu.md)|TODO|—|
|[B04](B04-mat-khau-email.md)|Cấp mật khẩu, token và chuyển thư|[B03](B03-lenh-va-audit.md)|TODO|—|
|[B05](B05-xac-thuc.md)|Đăng nhập, refresh và chặn quyền toàn hệ thống|[B04](B04-mat-khau-email.md)|TODO|—|
|[B06](B06-doi-mat-khau.md)|Đổi bắt buộc và đổi chủ động|[B05](B05-xac-thuc.md)|TODO|—|
|[B07](B07-quen-mat-khau.md)|Quên mật khẩu và xác minh OTP|[B06](B06-doi-mat-khau.md)|TODO|—|
|[B08](B08-pham-vi.md)|Ngữ cảnh tòa nhà và hợp đồng|[B05](B05-xac-thuc.md)|TODO|—|
|[B09](B09-quan-tri.md)|Đăng ký, tra cứu và quản trị quyền|[B08](B08-pham-vi.md)|TODO|—|
|[B10](B10-tai-khoan-hop-dong.md)|Tạo, liên kết và cấp lại theo hợp đồng|[B09](B09-quan-tri.md)|TODO|—|
|[B11](B11-nghiem-thu.md)|Hồi quy, OpenAPI và triển khai|[B07](B07-quen-mat-khau.md), [B10](B10-tai-khoan-hop-dong.md)|TODO|—|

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
