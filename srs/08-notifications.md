# 08 · Thông báo ứng dụng và email

Theo [00](00-contract.md). Nhận sự kiện đã commit từ 06,07. Quản lý mẫu theo tòa, lịch sử meeting_notifications và từng lần thử. Không thay đổi trạng thái đơn khi gửi lỗi.

## API

```text
Event = CREATED|DECLARED|CONFIRMED|CANCELLED|RESCHEDULED|REJECTED|EXPIRED|PAYMENT_RECORDED|PAYMENT_REVIEW|CHECKED_IN|COMPLETED|NO_SHOW
Channel = APP|EMAIL
TemplateInput = {buildingId:u,event:Event,audience:CUSTOMER|RECEPTION,channel:Channel,subject:s,body:s}
Cấu hình Template /templates theo 00
Notice = Entity + {bookingId:u,event:Event,subject:s,body:s,createdAt:t,readAt?:t}
GET /notifications?unread?:b → Page<Notice>
POST /notifications/{id}/read {} → Notice
State = QUEUED|SENT|FAILED
Attempt = {at:t,status:State,errorCode?:s,actorId:u}
Delivery = Entity + {bookingId:u,event:Event,recipientId:u,channel:Channel,status:State,attempts:[Attempt]}
GET /deliveries?buildingId:u&bookingId?:u&status?:State&channel?:Channel → Page<Delivery>
POST /deliveries/{id}/retry {} → Delivery
```

## Phân phối đề xuất

- CREATED gồm hướng dẫn chờ cọc cho khách ngoài. DECLARED thông báo đang chờ xác minh. CONFIRMED phát khi ghi nhận cọc hoặc xác nhận thuê, không gửi thêm PAYMENT_RECORDED cho cùng cọc. Đơn thuê xác nhận ngay chỉ gửi CONFIRMED. CANCELLED, RESCHEDULED, REJECTED, EXPIRED và PAYMENT_RECORDED (thu phần còn lại) gửi hai phía. PAYMENT_REVIEW chỉ lễ tân. CHECKED_IN, COMPLETED, NO_SHOW lưu sự kiện nội bộ, chưa yêu cầu gửi.
- Khách ngoài nhận APP và EMAIL theo contact.email. Khách thuê nhận APP và EMAIL nếu tenantEmail bật. Lễ tân đúng tòa nhận APP và EMAIL theo tài khoản. Mỗi người chỉ đọc và đánh dấu tin APP của chính mình. RECEPTION xem nhật ký và gửi lại theo tòa, ADMIN quản lý mẫu và nhật ký.
- Mỗi bộ tòa, sự kiện, đối tượng, kênh có một mẫu hiện hành. Biến dạng {{number}}, {{roomName}}, {{packageName}}, {{startAt}}, {{endAt}}, {{attendees}}, {{grandTotal}}, {{vatAmount}}, {{depositAmount}}, {{balanceDue}}, {{status}}, {{fullName}}, {{phone}}, {{email}}, {{transfer}} từ snapshot sự kiện. Từ chối biến lạ (UNKNOWN_VARIABLE), escape dữ liệu khách. Hướng dẫn sử dụng do Admin nhập trong mẫu. Chỉ hiển thị transfer khi chờ cọc.
- Email lễ tân phải đủ liên hệ, phòng, giờ, số người, gói, tổng, VAT, cọc và trạng thái. Email khách có mã đơn, chi tiết lịch, thanh toán, cọc, dư nợ và hướng dẫn. APP tóm tắt mã, trạng thái, thời gian và mở bookingId. FE hiển thị lỗi gửi riêng khỏi trạng thái đơn.
- Outbox có eventId, bookingId, version, event, occurredAt và snapshot. Xử lý theo version tăng trong từng đơn. Duy nhất eventId + recipientId + channel. QUEUED → SENT khi lưu tin APP hoặc nhà cung cấp email tiếp nhận, lỗi → FAILED kèm mã. Chỉ retry FAILED, khóa version rồi chuyển QUEUED, giữ nguyên nội dung và lịch sử. Sai trạng thái trả 409 INVALID_STATE.

## Nghiệm thu

Xác nhận khách ngoài có một lễ tân tạo bốn bản gửi. Phát lại eventId không nhân đôi. Email lỗi không làm mất tin APP. Retry chỉ tăng attempts của bản lỗi. Tắt tenantEmail vẫn có APP cho khách thuê.
