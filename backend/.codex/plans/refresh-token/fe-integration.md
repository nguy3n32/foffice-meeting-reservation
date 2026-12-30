# Tích hợp đăng nhập và làm mới phiên

Triển khai FE và API cùng site qua HTTPS. Đặt `AUTH_ALLOWED_ORIGINS` bằng danh sách origin FE phân cách bởi dấu phẩy, không kèm đường dẫn. Mặc định là `https://localhost:5173`. Nếu dùng Swagger UI, thêm origin của Swagger vào danh sách.

Với cả ba POST dưới đây, đặt `credentials: "include"` và header `X-Auth-Request: 1`. Trình duyệt tự gửi Origin. Không gửi Bearer token. Thiếu header hoặc Origin không hợp lệ sẽ nhận 403.

| API | Body | Kết quả |
| --- | --- | --- |
| `/api/auth/login` | JSON gồm `username`, `password` | 200, kiểm tra `data.changePassword` trước khi đọc token |
| `/api/auth/refresh-token` | Trống | 200, dữ liệu như login và cookie mới. Token không hợp lệ trả 401 |
| `/api/auth/logout` | Trống | 204, xóa cookie của phiên hiện tại |

Trình duyệt quản lý cookie `refresh_token` (HttpOnly, Secure, SameSite=Strict). Chỉ lưu access token trong bộ nhớ. Khi tải lại trang hoặc JWT hết hạn, gọi refresh một lần. Dùng chung yêu cầu đang chạy trong một tab và phối hợp giữa các tab bằng Web Locks. Đồng bộ logout với thao tác refresh để tránh ghi đè cookie. Chỉ thử lại API gốc một lần sau khi refresh thành công.

Nếu refresh trả 401, xóa access token và yêu cầu đăng nhập lại. Không tự động gửi lại token cũ khi mất phản hồi. Lần dùng lại thứ ba của cùng một token đã bị vô hiệu hóa sẽ thu hồi mọi refresh token đang hoạt động của người dùng. JWT có thể bị vô hiệu trước hạn do đổi mật khẩu, khóa tài khoản hoặc cập nhật quyền. JWT cũ thiếu uid hoặc cv cần đăng nhập lại.

`REFRESH_DURATION` tính bằng giây. Mỗi lần xoay vòng bắt đầu một thời hạn mới. Job dọn dữ liệu chạy lúc 03:00 Chủ nhật theo giờ Việt Nam, có thể thay đổi bằng `AUTH_CLEANUP_CRON` (cron Spring 6 trường).

## Backend 01 · Thay đổi cần tích hợp

- Login trả changePassword=false cùng accessToken và cookie khi có quyền vào ứng dụng. Nếu true, xóa phiên cục bộ và chỉ giữ changeToken, expiresAt trong bộ nhớ. Không gọi /me, refresh hoặc tải dữ liệu nền.
- Với các POST mới dưới /api/auth, gửi Origin qua trình duyệt, X-Auth-Request bằng 1, credentials include và Idempotency-Key UUID. Tái sử dụng key chỉ khi thử lại cùng yêu cầu. Không gửi token đổi mật khẩu dưới dạng Bearer.
- POST /api/auth/change-initial-password dùng changeToken, currentPassword, newPassword. POST /api/auth/change-password dùng Bearer JWT, currentPassword, newPassword. Thành công xóa phiên và đăng nhập lại.
- POST /api/auth/forgot-password nhận email. HTTP 202 trả requestId, expiresAt và resendAfterSeconds. POST /api/auth/forgot-password/confirm nhận requestId và code dạng chuỗi. Sau 202 kiểm tra thư, dùng mật khẩu tạm để đăng nhập và đổi bắt buộc. 429 đọc Retry-After theo giây.
- Nếu gặp 403 PASSWORD_CHANGE_REQUIRED thì dừng yêu cầu chờ, không refresh tự động. Khi không còn changeToken hợp lệ, điều hướng về đăng nhập.
- POST /api/user yêu cầu ADMIN có create:APP_USER và Idempotency-Key. Body chỉ gồm username, email, fullName. Với hợp đồng dùng POST /api/meeting/v1/contracts/{id}/accounts cho ADMIN hoặc MANAGER. Gửi If-Match theo phiên bản trong account-context, dạng số thập phân đặt trong dấu nháy kép. Khi cấp lại dùng phiên bản của Member.
- PUT /api/meeting/v1/accounts/{id} thay toàn bộ grants. Gửi MANAGER và RECEPTION theo tòa. Để cấp ADMIN, thêm ADMIN đồng nhất ở mọi tòa. Bỏ ADMIN ở tất cả tòa để gỡ quyền này. Không gửi EXTERNAL hoặc TENANT. Đọc version Account trước khi sửa.
