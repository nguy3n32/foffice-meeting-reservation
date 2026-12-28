# 02 · Danh mục phòng và gói dịch vụ

Theo [00](00-contract.md). Admin quản lý meeting_rooms và meeting_room_services. Một phòng vật lý có nhiều gói, mọi gói chiếm cùng roomId. Các mã dưới đây là dữ liệu khởi tạo, giá ở [04](04-pricing.md).

|Loại|m²|Tối đa|Thiết bị chung|Gói và dịch vụ|
|---|---:|---:|---|---|
|LARGE|45|40|1 máy chiếu, 2 TV, máy lạnh|LARGE_STD nước bình và ly|
|SMALL|25 tạm theo D12|10|Máy lạnh|TH1 nước bình và ly, màn hình tương tác|
|SMALL|25|10|Máy lạnh|TH2 nước đóng chai, màn hình tương tác|
|SMALL|25|10|Máy lạnh|TH3 nước bình và ly, không dùng màn hình|
|EVENT|65|55|Màn hình tương tác 86 inch|EVENT_STD|

## API

```text
RoomInput = {buildingId:u,code:s,name:s,kind:LARGE|SMALL|EVENT,areaM2:n,capacity:i,images:[s],equipment:[s],active:b,externalSale:b}
PackageInput = {buildingId:u,roomId:u,code:s,name:s,services:[s],active:b}
Cấu hình Room /rooms và Package /packages theo 00
GET /catalog?buildingId:u&contractId?:u&customerId?:u → Page<Offer>
Offer = {room:Room,packages:[Package]}
```

Mã duy nhất sau trim và viết hoa trong tòa đối với phòng, trong phòng đối với gói (409 DUPLICATE_CODE). Diện tích, sức chứa dương. Ảnh URL HTTPS. Không chuyển phòng sang tòa khác hoặc đổi phòng của gói. Cố định code và kind sau khi phát sinh tham chiếu. Chặn thay đổi làm đơn tương lai mất điều kiện phục vụ (409 ACTIVE_BOOKINGS).

Catalog cho người đăng nhập. customerId mặc định chính mình, chỉ lễ tân đặt hộ được thay. Không contractId chỉ hiện phòng active và externalSale. Có hợp đồng lọc thêm theo danh sách được cấp thay cho externalSale. Ẩn gói ngừng hoạt động và phòng không còn gói. FE hiển thị tiện ích chung cùng dịch vụ của gói, tự chọn nếu duy nhất, phòng nhỏ yêu cầu chọn rõ. Đổi phòng xóa gói cũ và báo giá. BE luôn xác thực cặp ID (PACKAGE_MISMATCH), hoạt động và quyền (ROOM_UNAVAILABLE).

## Nghiệm thu

Đối chiếu đủ ba loại, năm gói, số người và tiện ích bảng trên. TH3 không hiển thị màn hình như tiện ích đi kèm. Ngừng bán ngoài không làm mất lịch sử hay quyền thuê nội bộ còn hợp lệ.
