# 04 · Đơn giá, thuế và báo giá

Áp dụng [00](00-contract.md). Admin cấu hình meeting_room_pricing theo packageId và chính sách theo buildingId. Nạp dữ liệu mục 3 dưới dạng **VND/giờ chưa VAT**.

|Mã gói|REGULAR|AFTER_HOURS|
|---|---:|---:|
|LARGE_STD|500000|750000|
|TH1|300000|450000|
|TH2|350000|450000|
|TH3|250000|350000|
|EVENT_STD|600000|800000|

## API

```text
RateInput = range + {buildingId:u,packageId:u,regular:i,afterHours:i}
PolicyInput = range + {buildingId:u,vatRate:n,depositRate:n,holdMinutes?:i,invoiceRequired?:b,tenantEmail:b,cancelNoticeMinutes:i}
Cấu hình Rate /rates và Policy /policies theo 00
Selection = Slot + {packageId:u,contractId?:u,customerId?:u}
POST /quotes Selection → Quote
Line = {startAt:t,endAt:t,mode:REGULAR|AFTER_HOURS,rateId:u,hourlyRate:i,minutes:i,freeMinutes:i,chargedMinutes:i,net:i}
Price = {lines:[Line],subtotal:i,vatRate:n,vatAmount:i,grandTotal:i,depositRate:n,depositAmount:i,estimatedBalance:i}
Quote = {quoteId:u,selection:Selection,policyId:u,invoiceRequired:b,price:Price}
```

Slot từ 03. Quyền và khách như 02. Đơn giá dương. Nạp vatRate 0.10, depositRate 0.30 cho khách ngoài, cancelNoticeMinutes 720. holdMinutes nếu có phải dương. Trường tùy chọn thiếu nghĩa là chưa chốt. Không tự gán false hoặc 0.

## Xử lý

1. Kiểm tra 02, 03, hợp đồng 05 cho cả thời gian sử dụng. Báo giá không giữ phòng hay giờ. Đề xuất chọn chính sách theo ngày bắt đầu họp, giá theo ngày sử dụng từng đoạn, múi giờ tòa. Không có giá trả CONFIG_MISSING, không dùng giá gói khác.
2. D09 đề xuất cắt tại nửa đêm và biên khung, không làm tròn riêng thời lượng từng đoạn. D13 chỉ phân bổ phút miễn phí đủ điều kiện 05. chargedMinutes = minutes − freeMinutes. net = hourlyRate × chargedMinutes / 60. subtotal = tổng net. Chưa có danh mục phụ thu, không cho FE truyền thêm tiền.
3. vatAmount = subtotal × vatRate. grandTotal = subtotal + vatAmount. depositAmount = grandTotal × depositRate cho khách ngoài. Đơn miễn phí toàn phần trả tỷ lệ cọc và tiền cọc 0. Đơn thuê trả phí chờ D13. estimatedBalance = grandTotal − depositAmount. Tính thập phân chính xác, nếu phát sinh lẻ VND cần D11 trước khi trả kết quả.
4. FE trình bày từng đoạn, phút miễn phí, trước thuế, tỷ lệ và tiền VAT, tổng, tỷ lệ và tiền cọc, dự kiến còn lại. Đổi bất kỳ Selection nào phải lấy báo giá mới. BE gắn quoteId với actor, khách, lựa chọn và bản giá. Tạo đơn tính lại dưới khóa, thay đổi giá, giờ được trừ hoặc điều kiện thì 409 QUOTE_CHANGED, FE lấy báo giá mới cho khách xác nhận. Một quote chỉ sinh một đơn hoặc một lần sửa. Lưu nguyên giá trị, phiên bản cấu hình cùng đơn.

## Nghiệm thu

- Khách ngoài LARGE_STD 180 phút thường có subtotal 1500000, vatAmount 150000, grandTotal 1650000, depositAmount 495000, estimatedBalance 1155000. Thay giá sau đặt không đổi các số này.
- Giả lập D09 chia đoạn, TH1 thường 60 phút và ngoài giờ 30 phút cho 525000 trước thuế, VAT 52500, tổng 577500, cọc 173250. Kiểm đủ 10 ô giá bằng lịch 60 phút tương ứng.
