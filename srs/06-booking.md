# 06 · Đặt phòng và vận hành

Áp dụng [00](00-contract.md). meeting_bookings sở hữu trạng thái, thời gian, liên hệ và snapshot. DRAFT chỉ ở FE, chưa chiếm lịch. BE không nhận status, giá hay số giờ do FE tự tính.

## API

```text
Contact = {fullName:s,phone:s,email:s,company?:s,taxCode?:s,billingAddress?:s}
Create = {quoteId:u,contact:Contact}
Status = PENDING_PAYMENT|PENDING_VERIFICATION|CONFIRMED|CHECKED_IN|COMPLETED|CANCELLED|NO_SHOW|REJECTED|EXPIRED
Action = CANCEL|REJECT|CHECK_IN|COMPLETE|NO_SHOW|RESCHEDULE|DECLARE|VERIFY|COLLECT
Booking = Entity + {number:s,buildingId:u,customerId:u,contact:Contact,quote:Quote,roomName:s,packageName:s,status:Status,createdAt:t,holdExpiresAt?:t,cancelledAt?:t,checkedInAt?:t,completedAt?:t,reason?:s,heldMinutes:i,usedMinutes:i,paidAmount:i,balanceDue:i,allowedActions:[Action]}
POST /bookings Create → 201 Booking
GET /bookings/{id} → Booking
GET /bookings?buildingId:u&from?:t&to?:t&roomId?:u&status?:Status&customerId?:u → Page<Booking>
GET /bookings/{id}/history → Page<Change>
Change = {id:u,from?:Status,to:Status,action:s,at:t,actorId:u,reason?:s,version:i}
POST /bookings/{id}/actions {action:CANCEL|REJECT|CHECK_IN|COMPLETE|NO_SHOW,reason?:s} → Booking
POST /bookings/{id}/reschedule {quoteId:u,reason:s} → Booking
POST /bookings/{id}/quotes Selection → Quote
```

Quote và Selection theo 04. Khách xem của mình, RECEPTION và MANAGER xem theo tòa. Khoảng lọc giao lịch họp, bỏ biên nếu không truyền. Mã đơn duy nhất, tên phòng/gói lưu tại thời điểm đặt. FE dùng allowedActions do BE trả theo quyền, trạng thái, thời gian và chính sách, luôn kiểm lại ở BE. Ba hành động tiền ở 07. Hủy, từ chối, sửa cần lý do. Sai trạng thái trả 409 INVALID_STATE.

## Tạo đơn

1. Khách hoặc RECEPTION đặt hộ từ tài khoản đã chọn tại bước báo giá. Xác thực chủ quote và quyền đặt hộ. Liên hệ bắt buộc cho khách ngoài, đề xuất dùng chung cho khách thuê, email hợp lệ, điện thoại dạng chuỗi 8–15 chữ số có thể kèm + đầu. invoiceRequired yêu cầu đủ company, taxCode, billingAddress. FE giữ dữ liệu nhập nếu lỗi.
2. Từ quote đọc lại lựa chọn. Trong transaction 00 kiểm tra lại danh mục, khung giờ, lịch, hợp đồng, giá, số dư và hạn giữ. Lưu snapshot phòng, gói, giá, quy tắc, zone, actor, khách và số phút. Khách ngoài cần có hướng dẫn chuyển tiền hợp lệ ở 07. Nếu xung đột hiển thị phòng vừa hết chỗ và quay lại chọn lịch.
3. Ghi trạng thái đầu, history, outbox và trả Booking. Khách ngoài hiển thị đếm ngược theo holdExpiresAt, hết giờ tải lại đơn. Khách thuê hiển thị số phút giữ và dư nợ. BE tính hạn theo giờ máy chủ, D06 đề xuất createdAt + holdMinutes, cần chốt trường hợp vượt giờ bắt đầu.

## Ma trận chuyển trạng thái

P là cả hai trạng thái chờ cọc. Mọi dòng đều ghi history và sự kiện 08. Không thay đổi tiền trừ khi ghi rõ.

|Từ|Lệnh và người thực hiện|Đến|Tác động|
|---|---|---|---|
|DRAFT ngoài|Tạo|PENDING_PAYMENT|Giữ phòng có hạn|
|DRAFT thuê|Tạo nếu chính sách cho phép xác nhận trực tiếp D13|CONFIRMED|Chiếm phòng, HOLD phút đủ điều kiện|
|PENDING_PAYMENT|Khách khai báo hoặc lễ tân ghi hộ|PENDING_VERIFICATION|Giữ nguyên hạn và dư nợ|
|P|RECEPTION xác minh đủ cọc 07|CONFIRMED|Ghi thu, bỏ hạn giữ|
|P|BE khi now ≥ holdExpiresAt|EXPIRED|Giải phóng lịch kể cả khi đã khai báo|
|P|RECEPTION/MANAGER từ chối theo D05,15|REJECTED|Giải phóng, lưu lý do và chứng từ cũ|
|P hoặc CONFIRMED|Chủ đơn hoặc RECEPTION/MANAGER hủy trước giờ họp khi được phép|CANCELLED|Giải phóng, xử lý giờ theo 05, tiền theo D05|
|CONFIRMED|RECEPTION nhận phòng theo D08,15|CHECKED_IN|Ghi checkedInAt, tiếp tục chiếm phòng|
|CHECKED_IN|RECEPTION trả phòng theo D08,15|COMPLETED|Ghi completedAt, USE, giải phóng lịch|
|CONFIRMED|RECEPTION đánh dấu không đến khi đủ điều kiện D15|NO_SHOW|USE, giải phóng lịch|
|CONFIRMED|RECEPTION/MANAGER đổi lịch theo D05,13,15|CONFIRMED|Thay lịch nguyên tử, lưu cả hai snapshot|

Các trạng thái kết thúc không chuyển tiếp. Thu dư nợ sau họp nếu được duyệt không thay trạng thái. Không cho phép duyệt bỏ qua cọc. Nếu cần bước quản lý duyệt riêng, D15 phải bổ sung trạng thái và quyền trước triển khai.

Đổi lịch dùng báo giá theo ID đơn, cùng khách, hợp đồng và tòa, chỉ loại lịch của chính đơn đó. Tính cả giờ đang giữ của đơn khi báo giá. Khóa cả hai phòng, kiểm lại lịch và tiền trước khi thay, hoàn giữ cũ rồi giữ mới trong cùng giao dịch nếu được duyệt. Xung đột giữ nguyên lịch cũ. Không tự chuyển cọc hay tính phí.

## Nghiệm thu

Thiếu phone trả 400, không chiếm chỗ. Hai người gửi hai quote cùng phòng cùng giờ chỉ một 201, người còn lại 409. Gửi lại cùng key nhận cùng id. Hết hạn trong lúc xác minh xử lý theo 07. Không cho COMPLETE từ CONFIRMED. Job chạy lại không tạo trùng history. Đơn thuê no-show không thể hủy tiếp để hoàn giờ.
