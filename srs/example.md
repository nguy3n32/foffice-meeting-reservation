# Ví dụ kiểm thử tích hợp · khách ngoài

Dữ liệu giả định ở tòa Asia/Ho_Chi_Minh, lịch 09–12 là giờ thường, chưa cần thông tin hóa đơn, giữ 15 phút, xác minh thủ công. Các giả định này chỉ phục vụ kiểm thử. Mọi POST gửi key mới theo [00](00-contract.md) trừ khi thử lại. Các bước dùng tiền tố /api/meeting/v1.

### 1. POST /quotes

```json
{
  "roomId":"00000000-0000-4000-8000-000000000001",
  "packageId":"00000000-0000-4000-8000-000000000002",
  "startAt":"2027-01-05T09:00:00+07:00",
  "endAt":"2027-01-05T12:00:00+07:00",
  "attendees":20
}
```

```json
{
  "status":200,"message":"success",
  "data":{
    "quoteId":"00000000-0000-4000-8000-000000000003",
    "policyId":"00000000-0000-4000-8000-000000000004",
    "invoiceRequired":false,
    "selection":{
      "roomId":"00000000-0000-4000-8000-000000000001",
      "packageId":"00000000-0000-4000-8000-000000000002",
      "startAt":"2027-01-05T09:00:00+07:00",
      "endAt":"2027-01-05T12:00:00+07:00",
      "attendees":20
    },
    "price":{
      "lines":[{
        "startAt":"2027-01-05T09:00:00+07:00",
        "endAt":"2027-01-05T12:00:00+07:00",
        "mode":"REGULAR","rateId":"00000000-0000-4000-8000-000000000005",
        "hourlyRate":500000,"minutes":180,"freeMinutes":0,"chargedMinutes":180,"net":1500000
      }],
      "subtotal":1500000,"vatRate":0.10,"vatAmount":150000,"grandTotal":1650000,
      "depositRate":0.30,"depositAmount":495000,"estimatedBalance":1155000
    }
  }
}
```

### 2. POST /bookings

```json
{"quoteId":"00000000-0000-4000-8000-000000000003","contact":{"fullName":"Khách thử nghiệm","phone":"0900000000","email":"demo@example.org"}}
```

Nhận 201 Booking theo 06. Giả sử version 1, lấy id thay {id} ở bước sau. GET /bookings/{id}/payments lấy transfer.amount 495000 và nội dung chuyển khoản do BE sinh.

### 3. POST /bookings/{id}/declarations với If-Match "1"

```json
{"reference":"DEMO-001"}
```

### 4. Lễ tân POST /bookings/{id}/receipts với If-Match "2"

```json
{"kind":"DEPOSIT","amount":495000,"reference":"DEMO-001","evidenceRef":"DOC-001","receivedAt":"2027-01-04T08:05:00+07:00"}
```

Giả lập đơn tạo 08:00 ngày 04/01/2027, xác minh lúc 08:06 cùng ngày giờ Việt Nam. Kiểm các trường trong data sau từng thao tác.

|Bước|HTTP|version|status|paidAmount|balanceDue|
|---|---:|---:|---|---:|---:|
|2|201|1|PENDING_PAYMENT|0|1650000|
|3|200|2|PENDING_VERIFICATION|0|1650000|
|4|200|3|CONFIRMED|495000|1155000|
