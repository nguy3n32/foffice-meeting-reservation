# Kế hoạch quản lý refresh token

Phạm vi chỉ gồm thiết kế và tiêu chí nghiệm thu. Giữ access token JWT HS512 hiện tại. Mỗi lần đăng nhập tạo một phiên riêng, mỗi refresh token chỉ dùng thành công một lần.

## 1. Thống nhất hợp đồng API và cách lưu trên FE

Khai báo trong `src/main/java/vn/foffice/backend/auth/IAuthContract.java`, triển khai qua `AuthController`, `IAuthService` và `AuthServiceImpl`. Giữ định dạng `BaseResponse` cho phản hồi có nội dung.

| POST | Khi thành công |
| --- | --- |
| `/api/auth/login` | Sau khi xác thực, trả 200 với access token và thông tin người dùng như hiện tại. Trả refresh token qua `Set-Cookie`. |
| `/api/auth/refresh-token` | Đọc cookie, vô hiệu hóa token cũ, cấp refresh token mới qua cookie và trả 200 với access token mới trong JSON. Nạp lại role và scope từ CSDL. |
| `/api/auth/logout` | Vô hiệu hóa riêng refresh token trong cookie, xóa cookie với cùng tên và phạm vi, trả 204. Nếu thiếu hoặc token không còn hiệu lực, vẫn xóa cookie và trả 204. Không tăng bộ đếm dùng lại. |

- Loại trường `refreshToken` chưa dùng khỏi JSON của `LogInResDto`, cập nhật OpenAPI và thông báo cho FE. Đặt `Cache-Control: no-store` cho phản hồi cấp token.
- Giả định FE và API cùng site, dùng HTTPS. Chọn cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/auth`, bỏ `Domain`, đặt `Max-Age` theo thời gian sống còn lại. Nếu khác site, ưu tiên proxy cùng site trước khi triển khai. [Tham khảo thuộc tính cookie trên MDN](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Set-Cookie).
- FE chỉ giữ access token trong bộ nhớ. Khi tải lại trang hoặc access token hết hạn, gọi refresh kèm cookie. Không lưu token vào Web Storage. Ba API trên không yêu cầu Bearer token. FE bỏ header Authorization để JWT hết hạn không bị bộ lọc từ chối trước khi vào controller.
- Trong `SecurityConfig`, thay CORS wildcard bằng danh sách origin cụ thể, bật credentials, giới hạn method và header. Với cả ba POST, kiểm tra Origin theo danh sách và yêu cầu header riêng của FE, từ chối thiếu hoặc sai bằng 403 trước khi xử lý token. Cho phép preflight hợp lệ. [Hướng dẫn chống CSRF của OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html#employing-custom-request-headers-for-ajaxapi).

## 2. Lưu trạng thái trong PostgreSQL

- Thêm migration Flyway `V2__create_refresh_tokens.sql` nếu V2 còn trống. Tạo bảng `refresh_tokens` với khóa UUID, `user_id` tham chiếu `app_users.id`, `token_hash` duy nhất, `issued_at`, `expires_at`, `purge_at`, `disabled_at` có thể rỗng, lý do vô hiệu hóa và `reuse_count` mặc định 0. Dùng thời điểm UTC, lập chỉ mục cho `purge_at` và các token chưa bị vô hiệu hóa theo user.
- Sinh 32 byte ngẫu nhiên bằng SecureRandom, mã hóa Base64URL. Chỉ lưu SHA-256 của token. Che cookie và token trong log, kể cả log lỗi.
- Dùng `jwt.refreshable-duration` làm TTL tính bằng giây, kiểm tra giá trị dương. Mỗi token mới nhận đủ TTL từ lúc cấp. Tính sẵn `purge_at = expires_at + 2 × TTL` để thay đổi cấu hình sau này không ảnh hưởng dữ liệu cũ.

## 3. Xoay vòng và phát hiện dùng lại

Áp dụng [cơ chế xoay vòng trong RFC 9700 §4.14.2](https://www.rfc-editor.org/rfc/rfc9700.html#section-4.14.2) với ngưỡng thu hồi theo yêu cầu dự án.

1. Tra cứu bằng hash để xác định user. Trong giao dịch, khóa dòng user trước rồi đọc lại và khóa token. Dùng cùng thứ tự khóa cho login, refresh và logout để tránh cấp token xen giữa lúc thu hồi.
2. Nếu token chưa bị vô hiệu hóa và `now < expires_at`, đánh dấu đã dùng, tạo bản ghi mới và ký JWT trong cùng giao dịch. Khi lỗi, rollback toàn bộ. Chỉ gửi cookie sau commit.
3. Nếu token đã bị vô hiệu hóa, tăng bộ đếm riêng của token đó, kể cả khi đã hết hạn nhưng bản ghi vẫn còn. Lần dùng hợp lệ ban đầu không tính. Lần dùng lại 1 và 2 trả 401. Khi bộ đếm chuyển từ 2 sang 3, vô hiệu hóa mọi refresh token còn hiệu lực của user trên mọi thiết bị, ghi sự kiện và trả 401. Commit trước khi trả lỗi để tránh rollback bộ đếm và thao tác thu hồi.
4. Chỉ kích hoạt thu hồi một lần cho mỗi token cũ để lần thứ 4 trở đi không liên tục khóa các phiên đăng nhập mới. Token thiếu, không tìm thấy hoặc chỉ hết hạn trả cùng lỗi 401, không tăng bộ đếm.
5. FE phối hợp giữa các tab để mỗi lần chỉ có một yêu cầu refresh, tránh tự động gửi lại token cũ. Chỉ thử lại yêu cầu gốc một lần sau refresh thành công. Khi refresh thất bại với 401, xóa access token và yêu cầu đăng nhập lại. Không gửi cookie xóa trong phản hồi refresh lỗi vì có thể ghi đè cookie mới của yêu cầu đồng thời.

**Giới hạn** — Logout và thu hồi toàn bộ refresh token vẫn cho phép JWT đã cấp hoạt động đến khi hết hạn. Các thiết bị khác phải đăng nhập lại khi cần làm mới JWT. Muốn ngắt truy cập ngay cần bổ sung kiểm tra trạng thái phiên cho từng yêu cầu, ngoài phạm vi này.

## 4. Dọn dữ liệu hằng tuần

Bật Spring Scheduling. Đề xuất chạy mỗi Chủ nhật lúc 03:00 theo `Asia/Ho_Chi_Minh`, cho phép cấu hình lịch. Xóa theo lô khi `purge_at <= now`, bất kể trạng thái vô hiệu hóa. Với TTL 7 ngày, token hết hạn ngày 8 chỉ đủ điều kiện xóa từ ngày 22 cùng giờ. Không tính từ ngày logout. Nếu có nhiều instance, dùng khóa PostgreSQL để chỉ một instance chạy job. Ghi số dòng đã xóa, thời lượng và lỗi.

## 5. Kiểm thử và triển khai

- Dùng JUnit Jupiter, MockMvc và PostgreSQL thật cho kiểm thử giao dịch. Kiểm tra cookie, JSON, CORS, CSRF, JWT hết hạn, quyền mới sau refresh và logout lặp lại.
- Tạo hai phiên của A và một phiên của B. Kiểm tra logout chỉ ảnh hưởng phiên hiện tại. Dùng lại cùng token của A đến lần 3, xác nhận mọi phiên A bị thu hồi, B không bị ảnh hưởng. Đăng nhập lại rồi thử lần 4. Kiểm tra bộ đếm đã lưu sau mỗi 401.
- Gửi refresh đồng thời, xác nhận chỉ một yêu cầu thành công. Kiểm tra rollback khi ký JWT lỗi và tình huống refresh đua với thu hồi. Dùng đồng hồ cố định để kiểm tra ngay trước, đúng và sau mốc hết hạn và mốc xóa.
- Chạy `./gradlew test` và `./gradlew build` khi triển khai. Áp dụng migration trước khi bật luồng mới. Phối hợp phát hành FE và BE để header chống CSRF có sẵn khi bật kiểm tra. Phiên cũ chưa có cookie cần đăng nhập lại khi JWT hết hạn.
