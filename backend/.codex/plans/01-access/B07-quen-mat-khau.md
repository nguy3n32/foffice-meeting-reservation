# B07 · Quên mật khẩu và xác minh OTP

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B06](B06-doi-mat-khau.md)
- **Phạm vi** ACCT-04 · POST /api/auth/forgot-password và /api/auth/forgot-password/confirm

## Quan hệ bước

```mermaid
flowchart LR
B06 --> B07
B07 --> B11
```

## Tệp thực tế

auth/IRecoveryService.java, auth/dto/RecoveryDtos.java, auth/impl/RecoveryServiceImpl.java, auth/impl/RecoveryController.java.

Kiểm tra bằng OTP đồng thời và SMTP loopback. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo auth/{IRecoveryContract,IRecoveryService,RecoveryLimitRepository}.java, auth/impl/{RecoveryController,RecoveryServiceImpl}.java, auth/dto/{RecoveryReqDto,RecoveryTicketDto,RecoveryConfirmDto,RecoveryResultDto}.java, T/auth/RecoveryFlowTest.java. Sửa config/security/SecurityConfig.java.

## Trình tự thực hiện

1. Cho phép hai POST trên chain auth không cần JWT. Email đúng định dạng tối đa 100. Áp dụng giới hạn theo IP và khóa email đã chuẩn hóa, tăng counter nguyên tử, quá ngưỡng 429 kèm Retry-After. Dùng đồng hồ chung. Trả 202 {requestId,expiresAt,resendAfterSeconds} cho cả tài khoản không tồn tại, khóa hoặc đã xóa. Tách gửi mail khỏi request để giảm khác biệt thời gian.
2. Chỉ với user đủ điều kiện, khóa và xác nhận email, hủy RECOVERY cũ, tạo mã dạng chuỗi giữ số 0 đầu, liên kết email_key, cv, hạn, lần thử và queue OTP B04. Không thay hash, cờ hoặc phiên. Yêu cầu gửi lại dùng key mới sau cooldown.
3. Confirm nhận requestId và code. Khóa theo B06, kiểm user/email/cv, mục đích, hạn, số lần, mã và trạng thái. Sai trả 400 INVALID_RECOVERY_CODE. Persist lần thử thất bại theo outcome B03, không khóa tài khoản.
4. Thành công gọi B04 sinh mật khẩu tạm, bật cờ, thu hồi phiên, vô hiệu mã, queue TEMP_RECOVERY và audit cùng transaction. Xóa cookie, trả 202 {deliveryStatus:QUEUED,changePassword:true,loginRequired:true}. Không kiểm hợp đồng. Thư thất bại sau commit vẫn giữ cờ. Luồng tiếp theo B05 → B06.

## Luồng xử lý

```mermaid
flowchart TD
A[Email] --> B[202 cùng cấu trúc]
A --> C{Đủ điều kiện}
C -->|Có| D[Gửi OTP] --> E{Xác nhận}
C -->|Không| F[Không gửi]
E -->|Sai| G[Tăng lần thử]
E -->|Đúng| H[Cấp mật khẩu tạm] --> I[Đăng nhập và bắt buộc đổi]
```

## Mẫu triển khai

```java
if (!verification.valid()) {
    challenges.recordFailedAttempt(ticket.id());
    return RecoveryOutcome.invalidCode(); // map 400 sau commit
}
credentials.issueTemporary(user, MailKind.TEMP_RECOVERY);
return RecoveryOutcome.queued();
```

## Kiểm tra và hoàn tất

- [x] Test email không tồn tại, ban đầu vẫn login được, mã cũ sau resend, đổi email hoặc đổi mật khẩu, rollback khi outbox lỗi, confirm đồng thời, retry cùng key, không lộ mã trong response.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
