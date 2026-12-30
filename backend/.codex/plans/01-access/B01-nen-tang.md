# B01 · Hợp đồng HTTP, lỗi và kiểm thử nền

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** Không
- **Phạm vi** 00, 01 · mọi endpoint

## Quan hệ bước

```mermaid
flowchart LR
B01 --> B02
```

## Tệp thực tế

access/Errors.java, access/AccessProperties.java, access/dto/PageResDto.java, config/exception/GlobalExceptionHandler.java, config/jwt/JwtAuthenticationEntryPoint.java, common/enums/ErrorStatus.java, BackedApplication.java.

Kiểm tra bằng AccessErrorTest, AccessJourneyTest. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Sửa common/enums/ErrorStatus.java, config/exception/{BusinessException,GlobalExceptionHandler}.java, config/jwt/JwtAuthenticationEntryPoint.java, abstraction/BaseResponse.java. Tạo access/dto/PageResDto.java, config/security/ProblemWriter.java, access/AccessProperties.java, T/config/AccessErrorTest.java.

## Trình tự thực hiện

1. Chạy RefreshTokenTest, AuditorAwareImplTest và contextLoads trước sửa. Ghi baseline. Khai báo prefix /api/meeting/v1, giữ /api/auth và /api/user tuyệt đối. Thêm starter-validation trong build.gradle nếu classpath chưa có provider.
2. Bổ sung status 412, 422, 428, 429 và factory 202 Accepted. Chuẩn hóa code, detail, fields[{path,code}], decisionIds. HTTP và body khớp. Dùng mapper của ứng dụng cho filter, trả application/problem+json. Giữ logout 204 rỗng.
3. Bỏ rejectedValue, invalidValue, nội dung exception thô khỏi phản hồi và log. DTO chứa bí mật phải override toString. Từ chối field lạ trên DTO ghi, map JSON lỗi về 400 INVALID_INPUT. Kiểm tra page ≥ 0, size 1–100, mặc định 0/20, createdAt DESC rồi id ASC.
4. Bind access.* trong R/application.properties qua biến môi trường, validate khi khởi động. Liệt kê TTL changeToken, độ dài và TTL mã, cooldown, giới hạn IP/email, lần thử, retry mail, retention, chính sách mật khẩu. Không tự chốt ngưỡng vận hành từ ví dụ test.

## Luồng xử lý

```mermaid
flowchart TD
A[HTTP] --> B{Hợp lệ}
B -->|Có| C[Controller và service] --> D[BaseResponse]
B -->|Không| E[ProblemDetail]
C -->|Lỗi| E
```

## Mẫu triển khai

```java
public record PageResDto<T>(List<T> items, int page, int size, long total) {}
// Trong GlobalExceptionHandler
var fields = ex.getBindingResult().getFieldErrors().stream()
    .map(e -> Map.of("path", e.getField(), "code", "INVALID_INPUT"))
    .toList();
```

## Kiểm tra và hoàn tất

- [x] MockMvc kiểm 400, 401, 403, 422, 429, 202 và 204. Dùng chuỗi đánh dấu làm mật khẩu sai và kiểm cả log lẫn body không chứa giá trị đó.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
