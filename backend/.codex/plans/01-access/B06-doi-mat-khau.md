# B06 · Đổi bắt buộc và đổi chủ động

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B05](B05-xac-thuc.md)
- **Phạm vi** ACCT-02/03 · POST /api/auth/change-initial-password và /api/auth/change-password

## Quan hệ bước

```mermaid
flowchart LR
B05 --> B06
B06 --> B07
```

## Tệp thực tế

auth/IPasswordService.java, auth/dto/PasswordDtos.java, auth/impl/PasswordServiceImpl.java, auth/impl/PasswordController.java.

Kiểm tra bằng AccessJourneyTest, onlyOneChangeConsumesTheToken. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo auth/{IPasswordContract,IPasswordService}.java, auth/impl/{PasswordController,PasswordServiceImpl}.java, auth/dto/{InitialPasswordReqDto,ChangePasswordReqDto,PasswordResultDto}.java, T/auth/PasswordFlowTest.java. Sửa config/security/SecurityConfig.java và tách auth/RefreshCookieFactory.java từ AuthController.

## Trình tự thực hiện

1. Cả hai body có currentPassword, newPassword, nhánh bắt buộc thêm changeToken. Không trim, không nhận userId hoặc confirmPassword. Dùng 2 phương thức riêng, OpenAPI bearer-jwt chỉ cho change-password. Áp dụng header nguồn tin cậy cho thao tác xóa cookie.
2. Nhánh bắt buộc tra digest lấy userId, khóa user trước challenge, đọc lại purpose CHANGE, hạn, consumedAt, cv, cờ bật. Sai trả 401 INVALID_CHANGE_TOKEN. Nhánh chủ động lấy uid từ JWT và kiểm lại cv, cờ tắt dưới khóa. Không bao giờ dùng changeToken làm JWT.
3. So khớp currentPassword, trả 400 CURRENT_PASSWORD_INVALID. Trùng trả 422 PASSWORD_UNCHANGED, vi phạm policy trả 422 PASSWORD_POLICY_VIOLATION. Không tiêu thụ token khi nhập sai mật khẩu. Áp giới hạn thử.
4. Gọi B04 với temporary=false, audit và commit. Xóa cookie path /api/auth, Secure HttpOnly SameSite Strict. 200 data có changePassword=false, chỉ nhánh chủ động thêm loginRequired=true. Không cấp phiên hoặc gửi mật khẩu mới.

## Luồng xử lý

```mermaid
flowchart TD
A[changeToken] --> C[Khóa user và xác minh]
B[JWT] --> C
C --> D{Mật khẩu hợp lệ}
D -->|Không| E[Giữ trạng thái]
D -->|Có| F[Đổi hash và tắt cờ] --> G[Thu hồi mọi phiên] --> H[Đăng nhập lại]
```

## Mẫu triển khai

```java
if (!encoder.matches(request.currentPassword(), user.getPassword())) {
    throw invalidCurrentPassword();
}
policy.validateNew(request.newPassword(), user.getPassword());
credentials.replacePassword(user, request.newPassword(), false);
```

## Kiểm tra và hoàn tất

- [x] MockMvc kiểm sai cờ, thiếu Bearer, mã hết hạn, mật khẩu cũ sai, trùng, hai thiết bị và hai yêu cầu khác key dùng một token chỉ một thành công. Xác nhận JWT và cookie cũ hết hiệu lực.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
