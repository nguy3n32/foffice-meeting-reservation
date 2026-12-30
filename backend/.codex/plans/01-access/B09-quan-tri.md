# B09 · Đăng ký, tra cứu và quản trị quyền

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B08](B08-pham-vi.md)
- **Phạm vi** 01 · POST /registrations, GET /accounts, PUT /accounts/{id}, POST /api/user

## Quan hệ bước

```mermaid
flowchart LR
B08 --> B09
B09 --> B10
```

## Tệp thực tế

users/IAccountService.java, users/IUserService.java, users/UserContract.java, users/dto/AccountDtos.java, users/dto/UserReqDto.java, users/impl/AccountController.java, users/impl/AccountServiceImpl.java, users/impl/UserController.java, users/impl/UserServiceImpl.java.

Kiểm tra bằng Admin, LAST_ADMIN và đăng ký đồng thời. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo users/{IAccountContract,IAccountService,GrantRepository}.java, users/impl/{AccountController,AccountServiceImpl}.java, users/dto/{RegistrationDto,AccountDto,GrantDto,UpdateAccountDto}.java, T/users/AccountTest.java. Sửa users/{UserContract,IUserService,dto/UserReqDto,impl/UserController,impl/UserServiceImpl}.java và config/security/SecurityConfig.java.

## Trình tự thực hiện

1. Chỉ public POST /api/meeting/v1/registrations. Nhận username,password,email,fullName. Trim trừ password, validate giới hạn 50/100/100, email và policy. Dùng B03. Tái sử dụng factory tạo USER, fail nếu thiếu role. Đặt changePassword=false, trả 201 {userId}. Ánh xạ conflict theo tên index và constraint V1 sang USERNAME_TAKEN hoặc EMAIL_TAKEN kể cả race.
2. POST /api/user hiện nhận password và yêu cầu create:APP_USER. Thay DTO bằng username,email,fullName, từ chối field cũ. Giữ kiểm quyền tạo, giới hạn đường không có contract cho ADMIN hệ thống, MANAGER tạo qua B10 có phạm vi. Gọi chung factory cấp mật khẩu B04 và đặt cờ true. Ghi chú thay đổi client trước rollout.
3. GET /accounts?buildingId&q cho ADMIN, MANAGER, RECEPTION. So khớp chính xác username hoặc email chuẩn hóa, chỉ trả scope được phép. Đề xuất xác định khách ngoài thuộc tòa bằng quan hệ đặt phòng 06, không suy từ danh sách tòa mở bán. Trước 06 chỉ tra được user có liên kết, grant hoặc admin phù hợp. Chốt nguồn khách đặt hộ với FE.
4. PUT chỉ ADMIN, kiểm If-Match Account. active và grants thay toàn bộ, không sửa membership. Chỉ ghi MANAGER/RECEPTION theo tòa. Đề xuất biểu diễn ADMIN toàn cục bằng role_id, yêu cầu cùng lựa chọn ADMIN trên mọi tòa khi PUT, từ chối tập mâu thuẫn. EXTERNAL/TENANT là quyền suy ra, không ghi. Chốt biểu diễn ADMIN với FE trước bước ghi.
5. Serialize thay đổi admin bằng khóa giao dịch PostgreSQL chung trước khóa user, đọc lại quyền actor và đếm ADMIN active chưa xóa. Chặn 409 LAST_ADMIN. Cập nhật version cả khi chỉ grants đổi, thu hồi phiên bị ảnh hưởng và audit trước/sau không chứa bí mật.

## Luồng xử lý

```mermaid
flowchart TD
A[Đăng ký] --> B[USER tự đặt mật khẩu]
C[Admin tạo] --> D[USER dùng mật khẩu tạm]
E[Tra cứu] --> F[Lọc scope]
G[PUT] --> H{Còn Admin}
H -->|Có| I[Lưu grants và audit]
H -->|Không| J[409]
```

## Mẫu triển khai

```java
var role = roles.findByName("USER").orElseThrow(this::missingRole);
user.setRole(role);
user.setActive(true);
user.setChangePassword(false); // chỉ nhánh tự đăng ký
user.setPassword(encoder.encode(request.password()));
```

## Kiểm tra và hoàn tất

- [x] Kiểm gửi roles trái phép, trùng khác hoa thường, tài khoản bị khóa, chặn tạo password tùy ý ở API cũ, hai admin đồng thời hạ quyền không thể làm số admin về 0.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
