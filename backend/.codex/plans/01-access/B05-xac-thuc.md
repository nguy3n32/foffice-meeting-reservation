# B05 · Đăng nhập, refresh và chặn quyền toàn hệ thống

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B04](B04-mat-khau-email.md)
- **Phạm vi** ACCT-02 · POST /api/auth/login, /refresh-token, /logout

## Quan hệ bước

```mermaid
flowchart LR
B04 --> B05
B05 --> B06
B05 --> B08
```

## Tệp thực tế

auth/IAuthContract.java, auth/IAuthService.java, auth/LoginOutcome.java, auth/SessionTokens.java, auth/impl/AuthServiceImpl.java, auth/impl/AuthController.java, auth/dto/LogInReqDto.java, auth/dto/LogInResDto.java, auth/dto/ChangeRequiredDto.java, config/security/SecurityConfig.java, config/security/AccountStateFilter.java, config/jwt/JwtCustomDecoder.java.

Kiểm tra bằng RefreshTokenTest, LoginGate qua AccessJourneyTest. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Sửa auth/{IAuthContract,IAuthService,SessionTokens}.java, auth/impl/{AuthController,AuthServiceImpl}.java, auth/dto/LogInResDto.java, config/security/SecurityConfig.java, config/jwt/JwtCustomDecoder.java. Tạo auth/LoginOutcome.java, auth/dto/ChangeRequiredDto.java, config/security/AccountStateFilter.java, T/auth/LoginGateTest.java.

## Trình tự thực hiện

1. Dùng LoginOutcome có hai biến thể SessionTokens và RequiredChange. LogInResDto thêm changePassword=false. RequiredChange chỉ serialize changePassword=true, changeToken, expiresAt. Không cho toString lộ token. Cập nhật chữ ký interface, impl và OpenAPI oneOf cùng lúc.
2. Login tra id rồi khóa và tải mới user trước khi matches, tránh dùng entity đã cache trước lock. Sai thông tin/khóa/xóa trả lỗi đăng nhập chung. Cờ bật chỉ ghi challenge CHANGE, xóa cookie Max-Age=0, không gọi issue. Cờ tắt giữ flow cũ, thêm uid và cv vào JWT bên cạnh sub=username, roles, scope. JWT thiếu claim mới yêu cầu đăng nhập lại.
3. Chain thứ nhất chỉ matcher chính xác các POST sử dụng cookie hoặc không có Bearer của auth, giữ Origin và X-Auth-Request: 1, stateless. Tách change-password sang chain JWT thứ hai. Chặn auth path chưa định nghĩa. Cho phép preflight, bổ sung If-Match, Idempotency-Key và expose Retry-After. Dùng Nimbus validation và trả lỗi token qua entry point thay vì để BusinessException thoát khỏi filter.
4. Sau BearerTokenAuthenticationFilter kiểm user theo uid, active, deletedAt, cv. Sai phiên 401, phiên hợp lệ nhưng cờ bật trả 403 PASSWORD_CHANGE_REQUIRED qua ProblemWriter. Áp dụng cả ngoài /api/meeting. Không đăng ký filter hai lần. Không suy quyền tòa từ roles trong JWT.
5. Refresh giữ lockToken, rotation, phát hiện reuse và rollback khi ký lỗi. Token đã thu hồi trả 401, phiên hợp lệ có cờ bật phải disable rồi trả outcome 403 sau commit, xóa cookie. Không để expired Bearer làm hỏng refresh. Logout giữ 204. Cả hai nhánh login no-store.

## Luồng xử lý

```mermaid
flowchart TD
A[Login] --> B{Đúng mật khẩu và active}
B -->|Không| C[Từ chối]
B -->|Có| D{changePassword}
D -->|Có| E[Chỉ changeToken]
D -->|Không| F[JWT và cookie]
F --> G[Kiểm uid và cv] --> H{Cờ hiện hành}
H -->|Bật| I[403]
H -->|Tắt| J[Kiểm quyền tòa]
```

## Mẫu triển khai

```java
// Trong generateToken giữ subject hiện có
.claim("uid", user.getId().toString())
.claim("cv", user.getCredentialVersion())
// Kết quả yêu cầu đổi không chứa SessionTokens
public record ChangeRequiredDto(boolean changePassword,
        String changeToken, Instant expiresAt) {
    public String toString() { return "ChangeRequiredDto[redacted]"; }
}
```

## Kiểm tra và hoàn tất

- [x] Giữ toàn bộ RefreshTokenTest và AuditorAwareImplTest. Test cả hai nhánh cookie, JWT cũ, user khóa, refresh khi cờ bật, đổi mật khẩu song song login. Kiểm không tạo refresh_tokens khi buộc đổi.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
