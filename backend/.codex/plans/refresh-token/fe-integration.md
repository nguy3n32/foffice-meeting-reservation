# Tích hợp đăng nhập và làm mới phiên

Triển khai FE và API cùng site qua HTTPS. Đặt `AUTH_ALLOWED_ORIGINS` bằng danh sách origin FE phân cách bởi dấu phẩy, không kèm đường dẫn. Mặc định là `https://localhost:5173`. Nếu dùng Swagger UI, thêm origin của Swagger vào danh sách.

Với cả ba POST dưới đây, đặt `credentials: "include"` và header `X-Auth-Request: 1`. Trình duyệt tự gửi Origin. Không gửi Bearer token. Thiếu header hoặc Origin không hợp lệ sẽ nhận 403.

| API | Body | Kết quả |
| --- | --- | --- |
| `/api/auth/login` | JSON gồm `username`, `password` | 200, thông tin người dùng và `data.accessToken` |
| `/api/auth/refresh-token` | Trống | 200, dữ liệu như login và cookie mới. Token không hợp lệ trả 401 |
| `/api/auth/logout` | Trống | 204, xóa cookie của phiên hiện tại |

Trình duyệt quản lý cookie `refresh_token` (HttpOnly, Secure, SameSite=Strict). Chỉ lưu access token trong bộ nhớ. Khi tải lại trang hoặc JWT hết hạn, gọi refresh một lần. Dùng chung yêu cầu đang chạy trong một tab và phối hợp giữa các tab bằng Web Locks. Đồng bộ logout với thao tác refresh để tránh ghi đè cookie. Chỉ thử lại API gốc một lần sau khi refresh thành công.

Nếu refresh trả 401, xóa access token và yêu cầu đăng nhập lại. Không tự động gửi lại token cũ khi mất phản hồi. Lần dùng lại thứ ba của cùng một token đã bị vô hiệu hóa sẽ thu hồi mọi refresh token đang hoạt động của người dùng. JWT đã cấp còn hiệu lực đến khi hết hạn.

`REFRESH_DURATION` tính bằng giây. Mỗi lần xoay vòng bắt đầu một thời hạn mới. Job dọn dữ liệu chạy lúc 03:00 Chủ nhật theo giờ Việt Nam, có thể thay đổi bằng `AUTH_CLEANUP_CRON` (cron Spring 6 trường).
