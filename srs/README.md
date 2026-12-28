# SRS đặt phòng họp · bản dự thảo 1.0

[Nguồn nghiệp vụ v1.0 ngày 23/12/2026](../requirements/Dac_ta_nghiep_vu_dat_phong_hop.md), mục 1–19. Các dòng lỗi lặp “Xem phòng…” ở mục 5, 6, 15–17 được hiểu là khách thuê theo ngữ cảnh hợp đồng. Tên API, DTO, phân rã module, cách khóa và quyền chi tiết là thiết kế đề xuất. Chưa có API đặt phòng trong backend. Mỗi module đọc cùng [hợp đồng chung](00-contract.md). AC đánh số theo thứ tự mục 16.

|SRS và dữ liệu sở hữu|Mục nguồn|AC|
|---|---|---|
|[01 Tài khoản, phân quyền, đổi và quên mật khẩu](01-access.md)|5,7,15|9,12|
|[02 Phòng và gói](02-catalog.md)|2,3,13|1–3,15|
|[03 Khung giờ và lịch](03-calendar.md)|9,10,13|7,8,15|
|[04 Giá và báo giá](04-pricing.md)|3,4,10|2–7,15|
|[05 Hợp đồng và giờ miễn phí](05-credits.md)|5,6,13|9–11,16|
|[06 Đơn và vận hành](06-booking.md)|6–11,13|8,11,12,14|
|[07 Thu tiền và xác minh](07-payments.md)|4,7,8|5,6,14,16|
|[08 Thông báo](08-notifications.md)|5,8,12,13|13,16|
|[09 Báo cáo và nhật ký](09-reports.md)|13–15|16|

## Luồng tích hợp

1. Đăng nhập → lấy ngữ cảnh 01 → chọn phòng và gói 02 → kiểm tra 03. Khách thuê xem thêm số dư 05.
2. Lấy báo giá 04 → nhập liên hệ → gửi đơn 06. Chỉ BE điều phối giữ lịch và giữ giờ. Khách ngoài nhận chỉ dẫn 07 → khai báo → lễ tân đối soát. Khách thuê theo quy trình hợp đồng.
3. Lễ tân nhận phòng và kết thúc tại 06. Mỗi thay đổi phát sự kiện cho 08, lưu vết cho 09. FE tải lại chi tiết sau mỗi thao tác và khi quay lại màn hình.

## Sổ quyết định chờ duyệt

Mã D01–14 khớp mục 17. Chủ nghiệp vụ duyệt cùng kế toán với nội dung tiền. Trước khi duyệt chỉ dùng dữ liệu giả lập cho kiểm thử. Không tự chọn giá trị mặc định. Thiếu quyết định ảnh hưởng trực tiếp thì khóa riêng hành động đó theo 00. Khi duyệt ghi người duyệt, ngày, phiên bản, hiệu lực và cập nhật AC tương ứng.

|Mã|Cần chốt và phạm vi|
|---|---|
|D01|03 giờ thường, ngoài giờ, cuối tuần, lễ, nghỉ|
|D02|03/04 bước 15/30/60 phút, làm tròn, min/max, qua đêm|
|D03|05 trần tích lũy, xử lý khi hết hợp đồng, ngày cấp và kỳ đầu/cuối|
|D04|05/06 mốc tính 12 giờ và cách hoàn giờ đúng hạn|
|D05|06/07 hủy bởi khách hoặc tòa nhà, đổi lịch, phí, hoàn cọc, chênh lệch và tiền đến trễ|
|D06|06 thời hạn giữ chỗ và trường hợp sát giờ họp|
|D07|07 thủ công hay tích hợp ngân hàng|
|D08|07 thời điểm thu dư nợ và điều kiện nhận/trả phòng|
|D09|04 chia đoạn hay một giá khi giao khung|
|D10|03 thời gian đệm và phạm vi áp dụng|
|D11|04 VAT hiện 10%, làm tròn, phân bổ, xuất hóa đơn|
|D12|02 xác minh 25 m² cho phòng nhỏ|
|D13|04–07 giá, VAT, thu tiền vượt giờ, gói trả phí, thứ tự trừ phút và xác nhận đơn thuê|
|D14|06 điều kiện bắt buộc thông tin hóa đơn|
|D15|06 quyền duyệt, sửa, mốc check-in/out, no-show, xử lý giờ khi tòa nhà hủy|
|D16|09 định nghĩa doanh thu, giờ thực dùng, mẫu số khai thác và cọc treo|

Các phiên bản đầu chỉ mô tả giao diện dự kiến cho chính sách mở. Chưa đủ căn cứ để triển khai hoàn tiền, phí hủy, tự động đối soát ngân hàng hoặc phát hành hóa đơn. Khi chốt cần bổ sung contract riêng cho các nghiệp vụ này.

## Ví dụ tích hợp FE và BE

[Luồng JSON khách ngoài](example.md) dùng dữ liệu kiểm thử để đối chiếu request, response, version và số tiền qua từng bước.
