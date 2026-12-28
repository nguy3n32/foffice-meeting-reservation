# 03 · Giờ hoạt động và lịch trống

Theo [00](00-contract.md). Quản lý khung theo tòa, meeting_room_blackouts và tra cứu lịch. Đơn do [06](06-booking.md) sở hữu.

## API

```text
Band = {startMinute:i,endMinute:i,mode:REGULAR|AFTER_HOURS|CLOSED}
Day = {weekday:i,bands:[Band]}
Override = {date:d,bands:[Band]}
ScheduleInput = range + {buildingId:u,week:[Day],exceptions:[Override],stepMinutes:i,minMinutes:i,maxMinutes:i,overnight:b,bufferMinutes:i}
Cấu hình Schedule /schedules theo 00
Slot = {roomId:u,startAt:t,endAt:t,attendees:i}
POST /availability Slot + {contractId?:u,customerId?:u} → {available:b,reasons:[s]}
BlockInput = {buildingId:u,roomId:u,startAt:t,endAt:t,kind:MAINTENANCE|LOCK|INTERNAL,reason:s}
Block = Entity + BlockInput + {active:b}
GET /blocks?buildingId:u&from:t&to:t&roomId?:u → Page<Block>
POST /blocks BlockInput → 201 Block
POST /blocks/{id}/release {reason:s} → Block
```

- Admin cấu hình sau D01,02,10. Tuần đủ 1–7 (thứ hai đến chủ nhật). Ngoại lệ ngày duy nhất thay trọn ngày, gồm lễ và nghỉ. Mỗi ngày phủ liên tiếp [0,1440) phút địa phương không hở/trùng. Chọn lịch hiệu lực từng ngày. Đề xuất chỉ nhận mốc phút trên lưới từ 00:00, không tự làm tròn, bước 15/30/60, 0 < min ≤ max, đệm ≥ 0. Qua ngày kiểm từng ngày nếu được phép.
- FE dùng phạm vi khách như 02. Sai thứ tự, quá khứ, attendees < 1 trả INVALID_SLOT. Với truy vấn hợp lệ trả available khi reasons rỗng. Mã theo thứ tự CAPACITY_EXCEEDED, INVALID_DURATION, CLOSED, BLOCKED, SLOT_CONFLICT. Không lộ thông tin người đặt. Báo giá và tạo đơn dùng lại kiểm tra, trả lỗi đầu tiên, BLOCKED và SLOT_CONFLICT trả 409.
- Trùng khi cùng phòng và new.start < old.end và new.end > old.start. Đề xuất D10 cộng đệm một lần vào cuối mỗi lịch họp khi so sánh, không tính tiền đệm. Block dùng khoảng thực. Chặn block active, CONFIRMED, CHECKED_IN, hai trạng thái PENDING còn hạn. Không đợi job dọn đơn hết hạn. Sửa loại chính đơn đang sửa khỏi tập so sánh.
- MANAGER/ADMIN tạo và mở khóa, RECEPTION được xem. Tạo cần startAt < endAt, không chồng block hoặc đơn đang chiếm chỗ, cùng khóa giao dịch như đặt phòng. Mở lại block đã mở trả 409 INVALID_STATE. Lọc theo khoảng giao nhau. FE ghép blocks và bookings theo ngày/tuần/tháng địa phương, tải đủ trang, lớp khóa luôn hiển thị khi lọc khách.

## Nghiệm thu

Đệm 0, lịch 09–10 cho phép 10–11, chặn 09:59–11 nếu lưới cho phép. Gói khác cùng phòng vẫn trùng. 40/10/55 người hợp lệ theo loại, thêm một người bị chặn. Ngày lễ CLOSED thắng lịch tuần. Tạo block và đặt đồng thời chỉ một giao dịch thành công.
