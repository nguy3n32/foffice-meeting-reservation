# B03 · Giao dịch, chống trùng và audit

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B02](B02-du-lieu.md)
- **Phạm vi** 00 · mọi lệnh ghi mới

## Quan hệ bước

```mermaid
flowchart LR
B02 --> B03
B03 --> B04
```

## Tệp thực tế

access/CommandRepository.java, access/SecretService.java.

Kiểm tra bằng AccessConcurrencyTest, KEY_REUSED và rollback JAR. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo access/{CommandRepository,AuditRepository,ICommandService}.java, access/impl/CommandServiceImpl.java, access/dto/CommandContext.java, T/access/CommandServiceTest.java.

## Trình tự thực hiện

1. Parse Idempotency-Key UUID cho POST/PUT mới theo 00 và If-Match dạng "3" cho PUT, tạo/link theo Context, cấp lại theo Member. Thiếu version trả 428, sai định dạng 400, lệch 412 VERSION_CONFLICT. Login, refresh, logout giữ contract cũ.
2. Sau kiểm quyền, trong transaction dùng INSERT ON CONFLICT DO NOTHING theo actor hoặc anonymous + method + path + key. Fingerprint bằng MAC có khóa riêng trên payload chuẩn hóa và If-Match, giữ nguyên byte mật khẩu. Không lưu body gốc. Request trùng đọc kết quả đã commit trước kiểm version, khác fingerprint trả 409 KEY_REUSED.
3. Thực thi callback, ghi audit, response tối thiểu và outbox cùng transaction. Không cache JWT, cookie, mật khẩu hay token. Với đổi mật khẩu, JWT đã thu hồi vẫn trả 401, không bỏ qua xác thực để replay. Với mã một lần dùng cùng key có thể phát lại kết quả không bí mật. Không nhân đôi lần thử OTP khi retry cùng key.
4. Lỗi hạ tầng rollback. Lỗi cần giữ bộ đếm dùng outcome trả về sau commit rồi mới map lỗi ở controller. Dọn kết quả hết hạn theo lô, tận dụng mẫu RefreshTokenCleanup nhưng khóa job riêng.

## Luồng xử lý

```mermaid
flowchart TD
A[Quyền] --> B{Giành key}
B -->|Mới| C[Khóa và kiểm version] --> D[Ghi dữ liệu và audit] --> E[Commit]
B -->|Đã có| F{Fingerprint khớp}
F -->|Có| G[Phát lại]
F -->|Không| H[409]
```

## Mẫu triển khai

```java
int inserted = jdbc.sql("""
    INSERT INTO access_commands(scope,key,fingerprint,expires_at)
    VALUES (?,?,?,?) ON CONFLICT (scope,key) DO NOTHING
    """).params(scope, key, fingerprint, expiry).update();
if (inserted == 0) return replay(scope, key, fingerprint);
```

## Kiểm tra và hoàn tất

- [x] Hai thread cùng key chỉ tạo một audit và một thay đổi. Lỗi giữa transaction cho phép retry. Đổi payload, version cũ, actor khác và rollback đều có test.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
