# 07 · Đặt cọc, đối soát và thu phần còn lại

Theo [00](00-contract.md) và [trạng thái 06](06-booking.md). meeting_payments lưu sự kiện bất biến. Chứng từ là mã tham chiếu nội bộ, chưa có yêu cầu tải file.

## API

```text
BankInput = range + {buildingId:u,bankName:s,accountName:s,accountNumber:s}
Cấu hình Bank /banks theo 00
Transfer = {bankName:s,accountName:s,accountNumber:s,description:s,amount:i}
Receipt = {kind:DEPOSIT|BALANCE,amount:i,reference:s,evidenceRef:s,receivedAt:t}
Payment = Receipt + {id:u,bookingId:u,status:VERIFIED|REVIEW,actorId:u,recordedAt:t,reason?:s}
Declaration = {id:u,bookingId:u,reference?:s,actorId:u,declaredAt:t}
GET /bookings/{id}/payments → {transfer?:Transfer,declarations:[Declaration],payments:[Payment],grandTotal:i,paidAmount:i,balanceDue:i}
POST /bookings/{id}/declarations {reference?:s} → Booking
POST /bookings/{id}/receipts Receipt → Booking
```

- Chủ đơn xem hướng dẫn và lịch sử của mình, được DECLARE. RECEPTION được xem, khai hộ và ghi thu. MANAGER xem đối soát. Đề xuất chỉ nhân viên xem evidenceRef và reference chứng từ, vì vậy hai trường này tùy chọn ở Payment trả khách, bắt buộc ở Receipt ghi vào. If-Match theo Booking.
- Chọn Bank hiệu lực lúc tạo đơn, lưu snapshot. Transfer chỉ hiện khi còn chờ, amount bằng cọc sau VAT, description chứa mã đơn duy nhất. Giữ số 0 đầu tài khoản. Khai báo tạo Declaration, không tạo khoản thu và không gia hạn.
- D07 luồng thủ công đề xuất yêu cầu lễ tân đối chiếu tiền thực nhận với sao kê, nhập mã giao dịch, chứng từ, thời điểm nhận không sau hiện tại và amount > 0. VERIFY dùng DEPOSIT, COLLECT dùng BALANCE. Chống trùng reference toàn hệ thống (409 DUPLICATE_REFERENCE), duy nhất một cọc VERIFIED mỗi đơn. Tích hợp tự động nếu duyệt phải dùng cùng kiểm tra.
- Khóa theo 00, lấy giờ BE sau khóa. Cọc đúng số, còn hạn và trạng thái P thì ghi VERIFIED và CONFIRMED cùng giao dịch. Job hết hạn và ghi thu chỉ một bên thắng. Tại đúng hạn ưu tiên EXPIRED dù job chạy muộn. D08,13 quyết định thời điểm thu BALANCE trên CONFIRMED, CHECKED_IN hoặc COMPLETED. Đề xuất thu đúng toàn bộ dư nợ một lần.
- D05 đề xuất với tiền đến muộn, thiếu/thừa hoặc đơn đã giải phóng, ghi REVIEW kèm reason LATE, AMOUNT_MISMATCH hoặc CLOSED_BOOKING, trả 200 Booking tăng version, FE đọc lại payments và cảnh báo đối soát. Không tái giữ lịch, tự hoàn hoặc cộng vào paidAmount. Trước duyệt khóa ghi nhận ngoại lệ, vẫn hết hạn theo 06.
- paidAmount = tổng VERIFIED, balanceDue = grandTotal − paidAmount. Dư nợ trên đơn kết thúc bất thường chỉ là chênh lệch sổ, không tự đòi thu. Sau thay đổi phát sự kiện cho 08.

## Nghiệm thu

Với tổng 1650000, trước và sau khai báo dư nợ 1650000. Xác minh cọc 495000 còn 1155000. Thu đủ phần còn lại dư 0. Gửi lại mã giao dịch trên đơn khác không tăng tiền. Khi xác minh sau hạn dù phòng đã được đặt lại, đơn cũ không thể thành CONFIRMED.
