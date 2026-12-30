# B04 · Cấp mật khẩu, token và chuyển thư

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B03](B03-lenh-va-audit.md)
- **Phạm vi** ACCT-01/02/04 · dịch vụ nội bộ

## Quan hệ bước

```mermaid
flowchart LR
B03 --> B04
B04 --> B05
```

## Tệp thực tế

auth/ICredentialService.java, auth/ICredentialSender.java, auth/impl/CredentialServiceImpl.java, auth/impl/CredentialMailWorker.java, auth/impl/SmtpCredentialSender.java, auth/RefreshTokenRepository.java, build.gradle, R/application.properties.

Kiểm tra bằng SMTP loopback và failedDeliveryCanOnlyBeReissuedOnce. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo auth/{ICredentialService,ChallengeRepository,CredentialMailRepository,ICredentialSender}.java, auth/impl/{CredentialServiceImpl,CredentialMailWorker,SmtpCredentialSender}.java, T/auth/CredentialServiceTest.java, T/auth/CredentialMailWorkerTest.java. Sửa auth/RefreshTokenRepository.java, build.gradle và R/application.properties.

## Trình tự thực hiện

1. Dùng Clock, SecureRandom, PasswordEncoder hiện có. Tách validateNew, issueTemporary, replacePassword, issueChangeToken. Token opaque entropy cao lưu digest, OTP dùng MAC có khóa riêng gắn requestId. Cấu hình thời hạn và độ dài, kiểm khả năng của BCrypt theo byte UTF-8. Không ghi raw qua mapper hay log.
2. Khi đã khóa user, replacePassword encode đúng một lần, tăng credentialVersion, đặt cờ theo loại, vô hiệu challenge cũ, hủy thư cũ và revokeActive(userId,reason). Giữ overload cũ với REUSE và giới hạn reason 16 ký tự theo V2. Tạo user mới khởi tạo trước khi insert. Ghi mail TEMP_INITIAL, TEMP_RECOVERY hoặc OTP cùng giao dịch. Chỉ TEMP_INITIAL liên kết member cho thao tác cấp lại của nhân viên.
3. Dùng thư viện mã hóa xác thực có sẵn, khóa ngoài DB, key_id và nonce lưu cùng ciphertext. Thêm spring-boot-starter-mail nếu chọn SMTP. Worker dùng lease và FOR UPDATE SKIP LOCKED, commit nhận việc trước gọi SMTP. Kiểm tra user, phiên bản, challenge còn hạn ngay trước gửi. Dùng id thư làm khóa chống gửi lặp nếu provider hỗ trợ.
4. Thành công SENT, xóa bí mật. Lỗi tạm thử lại cùng nội dung với backoff cấu hình, hết lượt FAILED và xóa bí mật. Worker chết cho nhận lại sau lease. Chặn worker cũ ghi đè lease mới. Khi trạng thái thư ban đầu đổi, tăng version Member theo B10. Không đưa nội dung vào log gửi 08.

## Luồng xử lý

```mermaid
flowchart TD
A[Sinh bí mật] --> B[Hash và ghi outbox] --> C[Commit]
C --> D[Worker nhận thư] --> E{Còn hiệu lực}
E -->|Không| F[Hủy và xóa]
E -->|Có| G[Gửi thư]
G -->|Lỗi tạm| D
G -->|Thành công| H[SENT]
```

## Mẫu triển khai

```java
user.setPassword(passwordEncoder.encode(raw));
user.setChangePassword(temporary);
user.setCredentialVersion(user.getCredentialVersion() + 1);
tokens.revokeActive(user.getId(), "PASSWORD");
challenges.invalidateAll(user.getId());
```

## Kiểm tra và hoàn tất

- [x] Dùng fake sender, rollback không gửi, hai worker không nhận cùng lease, retry không sinh mật khẩu mới, thư sai phiên bản bị hủy, DB không còn bí mật sau gửi.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
