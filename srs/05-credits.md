# 05 · Hồ sơ thuê, hợp đồng và sổ giờ

Áp dụng [00](00-contract.md). MANAGER quản lý hồ sơ liên kết users, hợp đồng và gói quyền lợi. Số dư tenant_meeting_credits dùng chung theo hợp đồng, không nhân theo số tài khoản.

## API

```text
TenantInput = {buildingId:u,name:s,contactEmail:s,active:b}
PlanInput = {buildingId:u,name:s,monthlyMinutes:i,eligiblePackageIds:[u]}
ContractInput = range + {buildingId:u,tenantId:u,number:s,planId:u,roomIds:[u],active:b}
Cấu hình Tenant /tenants, Plan /plans, Contract /contracts theo 00 (MANAGER)
Balance = Entity + {contractId:u,availableMinutes:i,heldMinutes:i,monthlyMinutes:i}
GET /contracts/{id}/balance → Balance
GET /contracts/{id}/transactions?from?:t&to?:t → Page<Entry>
Entry = {id:u,contractId:u,bookingId?:u,kind:GRANT|HOLD|USE|RETURN|ADJUST,availableDelta:i,heldDelta:i,availableAfter:i,heldAfter:i,reason:s,actorId:u,createdAt:t,period?:s}
POST /contracts/{id}/adjustments {deltaMinutes:i,reason:s} → 201 Entry
```

Đọc số dư/sổ cho thành viên hợp đồng và MANAGER. Điều chỉnh chỉ MANAGER, If-Match theo Balance, delta khác 0, không sửa trực tiếp số đang giữ. MANAGER tra cứu theo mã hợp đồng duy nhất trong tòa. Mọi FK phải cùng tòa. Thành viên phải có liên kết LINKED với chính contractId theo [01](01-access.md), tài khoản và hồ sơ thuê đều active, hợp đồng active còn hạn tại lúc đặt và phủ lịch họp, phòng trong roomIds, nếu sai trả CONTRACT_INELIGIBLE. Thay plan không sửa kỳ đã cấp.

## Bút toán meeting_credit_transactions

Gói hiện cấp 240–480 phút/tháng. eligiblePackageIds chỉ nhận SMALL/TH3. TH1, TH2, LARGE, EVENT và khách ngoài luôn dùng 0 phút miễn phí. FE hiển thị số khả dụng và đang giữ riêng, lịch sử theo thời điểm tạo. Giá trị lưu theo phút nguyên.

|Sự kiện với m phút|Δ khả dụng|Δ giữ|Điều kiện|
|---|---:|---:|---|
|GRANT|+m|0|Job mỗi kỳ YYYY-MM theo zone, duy nhất contractId và kỳ, cộng vào dư cũ|
|HOLD|−m|+m|Trong giao dịch tạo đơn, m không vượt số khả dụng|
|USE|0|−m|Kết thúc, hủy muộn hoặc no-show|
|RETURN|+m|−m|Hủy đúng hạn theo D04|
|ADJUST|±m|0|Có người và lý do|

- Khóa số dư, không âm (409 INSUFFICIENT_CREDITS), bút toán bất biến. Một HOLD chỉ kết toán một lần, USE không trừ khả dụng lần hai. Lưu bookingId, thời gian và actor hệ thống cho job. Không phát sinh bút toán 0. D03 chưa chốt trần, kỳ lẻ, hết hạn, không tự xóa số dư.
- Nếu thiếu giờ, D13 cần quyết định xử lý phần thiếu trước khi giữ bất kỳ phút nào. Không tự chuyển thành khách ngoài. Hủy do tòa nhà hoặc từ chối đơn thuê cần D15.
- D04 đề xuất so sánh startAt − cancelledAt theo thời gian thực BE với ngưỡng snapshot. Đủ 12 giờ kể cả bằng thì RETURN, dưới ngưỡng USE. Không làm tròn giây. No-show luôn USE toàn bộ giờ đã giữ.

## Nghiệm thu

Cấp 360, dùng 120 rồi 180 còn 60, kỳ sau cộng 360 thành 420. Chạy lại job vẫn 420. Hai đơn khác phòng cùng tranh 60 phút cuối không thể cùng giữ 60. Với D04 như đề xuất, hủy trước 12:00:00 hoàn đủ, 11:59:59 không hoàn. Thử sửa số dư âm phải không tạo Entry.

## Liên kết tài khoản khách

Sau khi lưu hợp đồng, MANAGER có thể mở tab **Tài khoản khách**. ADMIN truy cập qua màn hình tra cứu hợp đồng rút gọn của [01](01-access.md). Cả hai dùng cùng API liên kết. TenantInput và ContractInput không nhận userIds. Liên kết thuộc từng hợp đồng, không tự sao chép khi tạo hợp đồng khác cho cùng hồ sơ. Không cho đổi tenantId khi hợp đồng còn liên kết (409 CONTRACT_HAS_MEMBERS). Thêm tài khoản không cấp lại giờ, không sửa gói, số dư hoặc lịch sử giao dịch.
