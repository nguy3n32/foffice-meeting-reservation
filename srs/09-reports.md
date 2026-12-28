# 09 · Báo cáo và nhật ký

Theo [00](00-contract.md). MANAGER xem báo cáo tòa phụ trách. MANAGER và ADMIN xem audit theo phạm vi quyền. Chỉ đọc dữ liệu đã commit từ 02–08.

## API

```text
Group = ROOM|CUSTOMER|DAY|MONTH
GET /reports?buildingId:u&from:t&to:t&groupBy:Group&roomId?:u&customerId?:u → Page<Row>
Row = {key:s,received:i,revenue?:i,usedMinutes?:i,availableMinutes?:i,utilization?:n,pendingDeposit?:i,cancelCount:i,noShowCount:i,decisionIds:[s]}
GET /audit-logs?buildingId:u&from:t&to:t&actorId?:u&resource?:s&resourceId?:u → Page<Audit>
Audit = {id:u,buildingId:u,actorId:u,action:s,resource:s,resourceId:u,at:t,reason?:s,before?:object,after?:object,requestId:u}
```

## Quy tắc tổng hợp

- key là UUID phòng/khách, YYYY-MM-DD hoặc YYYY-MM theo zone. Sắp key tăng. Chỉ trả nhóm có dữ liệu. Dùng [from,to) cho thời điểm sự kiện. Cộng riêng từng nguồn trước khi ghép để tránh nhân tiền khi có nhiều giao dịch hoặc thông báo.
- received là tổng VERIFIED theo receivedAt, loại REVIEW và khai báo. Đếm đơn duy nhất chuyển CANCELLED theo cancelledAt và NO_SHOW theo thời điểm history. Không dùng ngày tạo đơn thay ngày phát sinh.
- D16 đề xuất revenue theo tổng sau thuế snapshot đơn COMPLETED tại completedAt. pendingDeposit là tổng cọc VERIFIED chưa tất toán tại cuối kỳ, cần xác định cách tất toán khi hủy, hoàn hoặc bù trừ. Không cộng cọc lần hai vào revenue.
- Đề xuất usedMinutes là độ dài giao của khoảng nhận–trả thực tế đã hoàn tất với kỳ, chia tại biên ngày/tháng. availableMinutes là tổng phút mở theo lịch hiệu lực các phòng hoạt động trừ hợp các khoảng khóa, không trừ đơn đã đặt. utilization = usedMinutes / availableMinutes. Nhóm khách dùng cùng quỹ phút của các phòng trong bộ lọc. Không cộng các tỷ lệ giữa nhóm.
- Chỉ số chưa duyệt bỏ trường tương ứng, trả decisionIds chứa D16, FE ghi “Chờ xác nhận”. Mẫu số 0 bỏ utilization, hiển thị “Không áp dụng”. Không thay trường thiếu bằng 0. Khi đủ chính sách trả decisionIds rỗng.
- audit_logs ghi trong transaction của mỗi thay đổi gồm cấu hình, phân quyền, đặt hộ, sửa, hủy, lịch khóa, tiền, giờ, mẫu và gửi lại. before/after là trường thay đổi đã che dữ liệu cá nhân, bỏ before khi tạo. Không ghi mật khẩu, JWT, số tài khoản đầy đủ, nội dung chứng từ. Job có định danh hệ thống. Không có API sửa/xóa nhật ký.

## Nghiệm thu

Một đơn có hai khoản thu 495000 và 1155000 cùng kỳ, bốn thông báo vẫn cho received 1650000. Giao dịch tại to vào kỳ sau. Giả lập D16 mở 480 phút, khóa 60, dùng 210 cho tỷ lệ 0.5. Điều chỉnh giờ truy được người, lý do, trước/sau. Lễ tân không có quyền báo cáo nhận 403.
