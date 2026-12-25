ĐẶC TẢ NGHIỆP VỤ

CHỨC NĂNG QUẢN LÝ VÀ ĐẶT PHÒNG HỌP

Tài liệu yêu cầu nghiệp vụ dành cho Business Analyst, Developer và AI
Coding

Phiên bản: 1.0 \| Ngày lập: 23/12/2026

TÀI LIỆU DỰ THẢO -- CẦN XÁC NHẬN CÁC CHÍNH SÁCH CÒN MỞ

## QUẢN LÝ TÀI LIỆU

| Thuộc tính \| Mô tả \|

| --- \| --- \|

| Tên module \| Quản lý và đặt phòng họp / Meeting Room Booking \|

| Mục tiêu \| Số hóa việc tra cứu phòng, đặt lịch, tính giá, thu tiền
  cọc, quản lý quyền lợi giờ miễn phí và vận hành tại tòa nhà. \|

| Đối tượng đọc \| Chủ đầu tư/ban quản lý, lễ tân, kế toán, Business
  Analyst, Developer, AI Coding. \|

| Phiên bản \| 1.0 -- Bản tổng hợp từ mô tả nghiệp vụ ban đầu. \|

| Phạm vi \| Ứng dụng khách hàng và màn hình quản trị nội bộ. \|

## 1. MỤC TIÊU VÀ PHẠM VI

Xây dựng chức năng cho phép khách thuê văn phòng trong tòa nhà và khách
hàng bên ngoài tra cứu tình trạng phòng, lựa chọn phòng và dịch vụ, đặt
lịch, thanh toán/đặt cọc và nhận thông báo. Bộ phận lễ tân/ban quản lý
có thể tiếp nhận, xác minh thanh toán, xác nhận lịch, quản lý vận hành
và báo cáo.

Hệ thống cần hỗ trợ cấu hình linh hoạt để có thể bổ sung phòng, thay đổi
giá, khung giờ hoạt động, tỷ lệ đặt cọc và chính sách ưu đãi mà không
phải sửa mã nguồn.

## 2. DANH MỤC PHÒNG VÀ DỊCH VỤ

| Phòng \| Diện tích \| Sức chứa tối đa \| Trang thiết bị/dịch vụ \|

| --- \| --- \| --- \| --- \|

| Phòng họp lớn \| 45 m² \| 40 người \| 01 máy chiếu, 02 TV, máy lạnh,
  nước bình và ly. \|

| Phòng họp nhỏ \| 25 m² \| 10 người \| Màn hình tương tác trực tuyến
  (tùy gói), máy lạnh; lựa chọn dịch vụ nước theo gói. \|

| Phòng sự kiện \| 65 m² \| 55 người \| Màn hình tương tác 86 inch. \|

Lưu ý: Người dùng cung cấp diện tích phòng họp nhỏ là "25m3". Tài liệu
tạm chuẩn hóa thành 25 m² vì diện tích mặt bằng thông thường được biểu
thị bằng m². Cần xác nhận lại trước khi nghiệm thu.

## 3. BẢNG GIÁ DỊCH VỤ

Toàn bộ đơn giá dưới đây là đơn giá CHƯA bao gồm VAT 10%. Khi lập báo
giá, tính tổng tiền, tính tiền đặt cọc và hiển thị cho khách hàng, hệ
thống phải cộng VAT 10%.

| Phòng/gói \| Nội dung dịch vụ \| Trong giờ (chưa VAT) \| Ngoài giờ
  (chưa VAT) \|

| --- \| --- \| --- \| --- \|

| Phòng họp lớn \| Máy chiếu, 02 TV, máy lạnh, nước bình và ly \|
  500.000 đ/giờ \| 750.000 đ/giờ \|

| Phòng nhỏ -- TH1 \| Nước bình và ly + màn hình tương tác \| 300.000
  đ/giờ \| 450.000 đ/giờ \|

| Phòng nhỏ -- TH2 \| Nước đóng chai + màn hình tương tác \| 350.000
  đ/giờ \| 450.000 đ/giờ \|

| Phòng nhỏ -- TH3 \| Nước bình và ly, không sử dụng màn hình tương tác
  \| 250.000 đ/giờ \| 350.000 đ/giờ \|

| Phòng sự kiện \| Màn hình tương tác 86 inch \| 600.000 đ/giờ \|
  800.000 đ/giờ \|

## 4. QUY TẮC TÍNH GIÁ VÀ VAT

### 4.1. Nguyên tắc

-   Đơn giá cấu hình trong hệ thống là đơn giá chưa VAT.

-   VAT mặc định theo yêu cầu nghiệp vụ hiện tại: 10%; cần cho phép cấu
    hình để cập nhật khi chính sách thuế thay đổi.

-   Tổng trước thuế = tổng tiền thuê và các khoản phụ thu (nếu có).

-   Tiền VAT = tổng trước thuế × 10%.

-   Tổng thanh toán = tổng trước thuế + tiền VAT.

-   Tiền đặt cọc khách bên ngoài = 30% × tổng thanh toán đã bao gồm VAT.

-   Số tiền còn lại = tổng thanh toán đã bao gồm VAT -- tiền cọc đã
    nhận.

Ví dụ: Xem phòng, đặt phòng, xem giờ miễn phí, lịch sử, hủy theo chính
sách. phòng họp lớn 03 giờ trong giờ hoạt động.

| Khoản mục \| Cách tính \| Số tiền \|

| --- \| --- \| --- \|

| Tiền thuê chưa VAT \| 500.000 × 3 \| 1.500.000 đ \|

| VAT 10% \| 1.500.000 × 10% \| 150.000 đ \|

| Tổng tiền đã VAT \| 1.500.000 + 150.000 \| 1.650.000 đ \|

| Tiền cọc 30% \| 1.650.000 × 30% \| 495.000 đ \|

| Còn phải thanh toán \| 1.650.000 -- 495.000 \| 1.155.000 đ \|

Giao diện đặt phòng phải hiển thị riêng: tiền thuê chưa VAT, VAT 10%,
tổng tiền đã VAT, tỷ lệ và số tiền cọc, số tiền còn lại. Không được tính
30% trên giá chưa VAT.

### 4.2. Công thức hệ thống

subtotal = Σ (số giờ của từng khung giá × đơn giá chưa VAT)

vat_amount = subtotal × vat_rate

grand_total = subtotal + vat_amount

deposit_amount = grand_total × deposit_rate

balance_due = grand_total -- deposit_amount

Quy tắc làm tròn tiền, xử lý số lẻ khi tính block thời gian và cách phân
bổ VAT cần được thống nhất với kế toán trước khi triển khai chính thức.

## 5. PHÂN LOẠI KHÁCH HÀNG VÀ QUYỀN LỢI

| Tiêu chí \| Xem phòng, đặt phòng, xem giờ miễn phí, lịch sử, hủy theo
  chính sách. văn phòng \| Khách bên ngoài \|

| --- \| --- \| --- \|

| Tài khoản \| Tài khoản liên kết với hồ sơ/hợp đồng thuê còn hiệu lực.
  \| Tài khoản đăng ký trên ứng dụng. \|

| Đặt phòng \| Được đặt các loại phòng theo quyền được cấp. \| Được đặt
  các loại phòng được mở bán. \|

| Giờ miễn phí \| Có quyền lợi giờ miễn phí đối với phòng họp nhỏ theo
  gói hợp đồng. \| Không áp dụng. \|

| Thanh toán \| Trừ giờ miễn phí; phần phát sinh xử lý theo chính sách
  được cấu hình. \| Đặt cọc 30% tổng tiền đã bao gồm VAT. \|

| Thông báo \| Thông báo qua ứng dụng; email nếu cấu hình. \| Thông báo
  qua ứng dụng và email khách; email và app cho lễ tân. \|

## 6. NGHIỆP VỤ KHÁCH THUÊ VĂN PHÒNG

### 6.1. Cấp và cộng dồn giờ miễn phí

-   Số giờ miễn phí mỗi tháng do gói thuê/hợp đồng quy định, hiện nằm
    trong khoảng 04--08 giờ/tháng.

-   Đối với khách thuê văn phòng tại tòa nhà, quyền lợi giờ miễn phí chỉ
    áp dụng khi đặt Phòng họp nhỏ theo gói TH3 (nước bình và ly, không
    sử dụng màn hình tương tác). Xem phòng, đặt phòng, xem giờ miễn phí,
    lịch sử, hủy theo chính sách. không được sử dụng giờ miễn phí cho
    gói TH1, TH2, Phòng họp lớn hoặc Phòng sự kiện.

-   Giờ miễn phí được cộng theo chu kỳ tháng và cộng dồn số dư chưa sử
    dụng sang kỳ tiếp theo.

-   Khi khách đặt lịch, hệ thống kiểm tra số dư giờ miễn phí và ghi nhận
    số giờ dự kiến sử dụng.

-   Ví dụ: khách được cấp 06 giờ/tháng; dùng 02 giờ còn 04 giờ; dùng
    tiếp 03 giờ còn 01 giờ; kỳ sau cộng thêm 06 giờ thì số dư thành 07
    giờ.

-   Cần có sổ giao dịch giờ miễn phí để ghi nhận cấp mới, sử dụng, hoàn
    lại, điều chỉnh thủ công và lý do.

Cần xác nhận thêm: có giới hạn số dư giờ miễn phí tích lũy tối đa hay
không; số giờ còn lại được xử lý thế nào khi hợp đồng thuê chấm dứt.

### 6.2. Hủy lịch và không đến sử dụng

-   Khách đã đặt phòng nhưng không họp sẽ bị trừ số giờ miễn phí đã đặt.

-   Khách phải thông báo hủy trước ít nhất 12 giờ để không bị trừ giờ
    miễn phí.

-   Hủy trước đủ 12 giờ: hoàn lại giờ miễn phí đã giữ/trừ theo quy tắc
    được xác nhận.

-   Hủy dưới 12 giờ hoặc không đến: không hoàn giờ miễn phí; ghi nhận
    lịch sử hủy muộn/no-show.

-   Hệ thống lưu thời điểm đặt, thời điểm hủy, thời điểm bắt đầu, số giờ
    đã giữ và số giờ thực tế bị trừ.

Cần xác nhận cách tính mốc 12 giờ theo thời điểm bắt đầu lịch, và trường
hợp khách thuê đặt phòng nhưng thanh toán tiền mặt/chuyển khoản cho phần
vượt giờ miễn phí.

## 7. QUY TRÌNH ĐẶT PHÒNG CỦA KHÁCH BÊN NGOÀI

-   Khách đăng ký/đăng nhập ứng dụng.

-   Chọn tòa nhà (nếu hệ thống có nhiều tòa nhà), loại phòng và ngày cần
    sử dụng.

-   Chọn giờ bắt đầu, giờ kết thúc và số lượng người tham dự.

-   Với phòng họp nhỏ, chọn một trong ba gói TH1, TH2 hoặc TH3.

-   Nhập đầy đủ thông tin người đặt: họ tên, công ty/đơn vị (nếu có), số
    điện thoại, email và thông tin liên hệ cần thiết.

-   Hệ thống kiểm tra sức chứa, lịch trống và điều kiện đặt phòng.

-   Hệ thống tính tiền thuê chưa VAT, VAT 10%, tổng tiền đã VAT, tiền
    cọc 30% trên tổng tiền đã VAT và số tiền còn lại.

-   Khách xác nhận yêu cầu và thực hiện chuyển khoản tiền cọc vào tài
    khoản ngân hàng công ty.

-   Hệ thống ghi nhận thông tin yêu cầu/thanh toán; lễ tân xác minh giao
    dịch tự động hoặc thủ công.

-   Khi tiền cọc được xác nhận, hệ thống chuyển đơn sang trạng thái
    Confirmed và gửi thông báo cho khách hàng, lễ tân.

Thông tin bắt buộc cần thu thập: họ tên người đặt, số điện thoại, email,
số lượng người tham dự, ngày/giờ bắt đầu, ngày/giờ kết thúc, loại phòng
và gói dịch vụ (nếu có). Thông tin công ty, mã số thuế và địa chỉ xuất
hóa đơn có thể là trường bổ sung hoặc bắt buộc tùy quy định kế toán.

## 8. THANH TOÁN, ĐẶT CỌC VÀ XÁC NHẬN

-   Tất cả trường hợp khách bên ngoài đặt phòng đều phải đặt cọc 30%
    tổng giá trị đã bao gồm VAT.

-   Thông tin chuyển khoản phải thể hiện số tiền, ngân hàng, chủ tài
    khoản, số tài khoản và nội dung chuyển khoản do hệ thống sinh hoặc
    hướng dẫn.

-   Không coi việc khách bấm nút 'Đã chuyển khoản' là bằng chứng đã nhận
    tiền.

-   Có thể tích hợp cổng/đối soát ngân hàng để tự động xác nhận; nếu
    chưa tích hợp, lễ tân có quyền xác nhận thủ công và phải lưu người
    xác nhận, thời điểm xác nhận, mã giao dịch/chứng từ.

-   Sau khi xác nhận cọc, gửi xác nhận đặt phòng cho khách qua app và
    email; đồng thời gửi email và thông báo app cho lễ tân.

-   Cần có quy tắc thời hạn giữ chỗ khi chờ thanh toán; quá thời hạn mà
    chưa xác nhận tiền thì tự động hết hạn và giải phóng lịch.

Các chính sách hoàn cọc, hủy bởi khách, hủy bởi tòa nhà, đổi lịch và xử
lý thanh toán thiếu/thừa chưa được cung cấp; cần được chủ nghiệp vụ xác
nhận trước khi triển khai.

## 9. QUY TẮC KIỂM TRA LỊCH VÀ SỨC CHỨA

-   Không cho phép đặt vượt sức chứa: phòng lớn tối đa 40 người; phòng
    nhỏ tối đa 10 người; phòng sự kiện tối đa 55 người.

-   Không cho phép hai đơn đặt cùng một phòng có thời gian giao nhau nếu
    đơn trước đang ở trạng thái giữ chỗ hợp lệ, chờ xác minh trong thời
    gian giữ chỗ hoặc đã xác nhận.

-   Khi khách gửi yêu cầu cuối cùng, hệ thống phải kiểm tra lại lịch
    trong giao dịch dữ liệu để ngăn hai người đồng thời đặt cùng một
    khung giờ.

-   Các lịch bảo trì, khóa phòng, sự kiện nội bộ hoặc lịch do Admin tạo
    phải được tính là thời gian không khả dụng.

-   Quy tắc giao nhau: lịch mới bị trùng khi Start_new \< End_existing
    và End_new \> Start_existing.

-   Cần xác định có thời gian đệm giữa hai cuộc họp để vệ sinh/chuẩn bị
    phòng hay không.

## 10. KHUNG GIỜ VÀ CÁCH TÍNH THỜI LƯỢNG

Đơn giá trong giờ và ngoài giờ đã được cung cấp, nhưng khung giờ cụ thể
chưa được xác định. Hệ thống cần cho phép Admin cấu hình giờ bắt đầu/kết
thúc trong giờ, ngoài giờ, cuối tuần, ngày lễ và ngày nghỉ.

Nếu một lịch đặt đi qua cả khung giờ trong giờ và ngoài giờ, đề xuất hệ
thống chia thời lượng thành từng đoạn và áp dụng đúng đơn giá cho từng
đoạn. Cần xác nhận quy tắc này.

Cần chốt đơn vị tính: giờ tròn, block 30 phút hay block 15 phút; quy tắc
làm tròn thời lượng; thời gian tối thiểu/tối đa mỗi lần đặt; có cho phép
đặt qua đêm hay không.

## 11. TRẠNG THÁI ĐƠN ĐẶT PHÒNG

| Trạng thái \| Ý nghĩa / điều kiện \|

| --- \| --- \|

| Draft \| Khách đang nhập thông tin, chưa gửi yêu cầu. \|

| Pending Payment \| Đơn đã tạo, chờ khách thanh toán cọc. \|

| Pending Verification \| Khách khai báo đã chuyển khoản; chờ đối
  soát/xác minh. \|

| Confirmed \| Đã xác nhận cọc hoặc được xác nhận theo chính sách khách
  thuê. \|

| Checked In \| Khách đã đến và nhận phòng. \|

| Completed \| Cuộc họp đã kết thúc. \|

| Cancelled \| Đơn đã bị hủy. \|

| No-show \| Khách không đến sử dụng. \|

| Rejected \| Lễ tân/Quản lý từ chối yêu cầu. \|

| Expired \| Hết thời gian giữ chỗ/thanh toán. \|

Cần định nghĩa chuyển trạng thái hợp lệ, quyền được chuyển trạng thái và
hành động phát sinh tương ứng (giải phóng lịch, hoàn giờ miễn phí, ghi
nhận tiền cọc, gửi thông báo). Không phải mọi trạng thái đều áp dụng cho
tất cả nhóm khách.

## 12. THÔNG BÁO

| Người nhận \| Kênh \| Nội dung \|

| --- \| --- \| --- \|

| Lễ tân \| Email \| Thông tin khách, phòng, thời gian, số người, gói
  dịch vụ, tổng tiền, VAT, cọc và trạng thái. \|

| Lễ tân \| Thông báo trên app quản lý \| Có yêu cầu đặt phòng mới;
  trạng thái thanh toán/xác nhận/hủy. \|

| Khách hàng \| Thông báo trên app \| Tiếp nhận yêu cầu, chờ thanh toán,
  xác nhận, thay đổi hoặc hủy lịch. \|

| Khách hàng \| Email \| Chi tiết lịch đặt, thông tin thanh toán, tiền
  cọc, số tiền còn lại và hướng dẫn sử dụng phòng. \|

Thông báo phải được gửi theo sự kiện; lưu lịch sử gửi, trạng thái gửi
thành công/thất bại và cho phép gửi lại khi lỗi.

## 13. CHỨC NĂNG QUẢN TRỊ CHO LỄ TÂN/ADMIN

-   Quản lý danh mục phòng: tên, mã phòng, diện tích, sức chứa, hình
    ảnh, thiết bị, trạng thái hoạt động.

-   Quản lý gói dịch vụ và đơn giá: giá trong giờ, ngoài giờ, VAT, tỷ lệ
    cọc và hiệu lực áp dụng.

-   Quản lý lịch: xem theo ngày/tuần/tháng; lọc theo phòng, trạng thái
    và khách hàng.

-   Tạo đặt phòng hộ khách; sửa lịch theo quyền; hủy lịch và ghi nhận lý
    do.

-   Khóa phòng/bảo trì/đặt lịch nội bộ.

-   Xác minh tiền cọc, ghi nhận thanh toán còn lại, xem chứng từ và lịch
    sử giao dịch.

-   Quản lý hồ sơ khách thuê, hợp đồng, gói quyền lợi và giờ miễn phí.

-   Điều chỉnh giờ miễn phí có lý do và lưu nhật ký người thao tác.

-   Báo cáo doanh thu theo phòng, thời gian, khách hàng; số giờ sử dụng;
    tỷ lệ khai thác; tiền cọc còn treo; số lượt hủy/no-show.

-   Quản lý mẫu email, nội dung thông báo và nhật ký gửi.

## 14. CẤU TRÚC DỮ LIỆU ĐỀ XUẤT

| Bảng dữ liệu \| Mục đích \|

| --- \| --- \|

| meeting_rooms \| Danh mục phòng, sức chứa, diện tích, trạng thái. \|

| meeting_room_services \| Thiết bị, dịch vụ và các gói dịch vụ. \|

| meeting_room_pricing \| Giá theo phòng/gói/khung giờ/ngày áp dụng. \|

| meeting_bookings \| Thông tin đơn đặt phòng, thời gian, khách, trạng
  thái, snapshot giá. \|

| meeting_booking_attendees \| Số lượng và thông tin người tham dự (nếu
  cần quản lý chi tiết). \|

| meeting_payments \| Tiền cọc, thanh toán còn lại, giao dịch, chứng từ,
  trạng thái đối soát. \|

| tenant_meeting_credits \| Chính sách và số dư giờ miễn phí theo khách
  thuê/hợp đồng. \|

| meeting_credit_transactions \| Sổ giao dịch cộng/trừ/hoàn/điều chỉnh
  giờ miễn phí. \|

| meeting_notifications \| Lịch sử thông báo email/app. \|

| meeting_room_blackouts \| Lịch khóa phòng, bảo trì, sự kiện nội bộ. \|

| audit_logs \| Nhật ký thao tác của nhân viên/Admin. \|

Yêu cầu dữ liệu: lưu snapshot đơn giá, thuế suất, tổng tiền và chính
sách tại thời điểm đặt; không tính lại đơn cũ theo bảng giá mới. Lưu
thời gian tạo/cập nhật, người thao tác và múi giờ thống nhất.

## 15. PHÂN QUYỀN

| Vai trò \| Quyền chính \|

| --- \| --- \|

| Xem phòng, đặt phòng, xem giờ miễn phí, lịch sử, hủy theo chính sách.
  \| Xem phòng, đặt phòng, xem giờ miễn phí, lịch sử, hủy theo chính
  sách. \|

| Khách bên ngoài \| Đăng ký, đặt phòng, thanh toán cọc, xem lịch và
  trạng thái đơn của mình. \|

| Lễ tân \| Xem và xử lý lịch, xác minh thanh toán, tạo đặt hộ,
  check-in/check-out, gửi thông báo. \|

| Quản lý tòa nhà \| Duyệt/từ chối theo phân quyền, khóa phòng, điều
  chỉnh vận hành, xem báo cáo. \|

| Admin hệ thống \| Cấu hình phòng, giá, VAT, khung giờ, tỷ lệ cọc,
  người dùng và phân quyền. \|

## 16. TIÊU CHÍ NGHIỆM THU (ACCEPTANCE CRITERIA)

-   [ ] Hiển thị đúng 03 loại phòng, diện tích, sức chứa và tiện ích.

-   [ ] Phòng nhỏ có đủ 03 gói TH1, TH2, TH3 với đơn giá đúng.

-   [ ] Tất cả đơn giá được hiểu là chưa VAT.

-   [ ] Tổng tiền hiển thị VAT 10% và tổng thanh toán đã VAT.

-   [ ] Tiền cọc khách bên ngoài bằng 30% tổng thanh toán đã VAT.

-   [ ] Số tiền còn lại bằng tổng đã VAT trừ tiền cọc đã nhận.

-   [ ] Tính đúng giá trong giờ/ngoài giờ theo cấu hình.

-   [ ] Không cho phép đặt vượt sức chứa hoặc trùng lịch.

-   [ ] Xem phòng, đặt phòng, xem giờ miễn phí, lịch sử, hủy theo chính
    sách. xem được số giờ miễn phí và lịch sử cộng/trừ.

-   [ ] Giờ miễn phí cộng dồn đúng chu kỳ và chỉ được trừ khi khách thuê
    đặt Phòng họp nhỏ -- TH3.

-   [ ] Hủy trước/ sau mốc 12 giờ được xử lý theo chính sách đã duyệt.

-   [ ] Khách bên ngoài bắt buộc nhập đủ thông tin và số người tham dự.

-   [ ] Lễ tân nhận email và thông báo app; khách nhận thông báo
    app/email.

-   [ ] Không xác nhận đặt phòng chỉ dựa vào thao tác khai báo đã chuyển
    khoản.

-   [ ] Admin quản lý được phòng, giá, khung giờ, VAT, tỷ lệ cọc và lịch
    khóa phòng.

-   [ ] Có lịch sử thao tác, thanh toán, thông báo và giao dịch giờ miễn
    phí.

## 17. CÁC VẤN ĐỀ CẦN CHỦ NGHIỆP VỤ XÁC NHẬN

| STT \| Vấn đề cần quyết định \| Đề xuất / ghi chú \|

| --- \| --- \| --- \|

| 1 \| Khung giờ trong giờ và ngoài giờ \| Cần cung cấp giờ bắt đầu/kết
  thúc; quy định cuối tuần/ngày lễ. \|

| 2 \| Đơn vị tính thời gian \| Chọn giờ tròn, block 30 phút hoặc 15
  phút; đề xuất block 30 phút. \|

| 3 \| Giới hạn tích lũy giờ miễn phí \| Giờ miễn phí chỉ áp dụng cho
  Phòng họp nhỏ -- TH3. Cần xác nhận giới hạn tích lũy. \|

| 4 \| Hủy lịch của khách thuê \| Xác nhận cách tính đủ 12 giờ; có hoàn
  giờ nếu hủy đúng hạn không. \|

| 5 \| Khách bên ngoài hủy/đổi lịch \| Quy định hoàn cọc, phí hủy, đổi
  lịch và trường hợp tòa nhà hủy. \|

| 6 \| Thời hạn giữ chỗ chờ cọc \| Ví dụ 15/30 phút hay thời hạn khác;
  quá hạn tự giải phóng lịch. \|

| 7 \| Xác nhận tiền cọc \| Tích hợp đối soát ngân hàng hay lễ tân xác
  nhận thủ công. \|

| 8 \| Thanh toán phần còn lại \| Thu trước cuộc họp, khi check-in hay
  sau khi kết thúc. \|

| 9 \| Khung giờ giao nhau \| Nếu lịch qua cả trong giờ và ngoài giờ thì
  chia giá theo từng đoạn hay áp dụng một mức. \|

| 10 \| Thời gian đệm giữa các lịch \| Có cần thời gian chuẩn bị/vệ sinh
  phòng không. \|

| 11 \| Thuế VAT \| Tạm áp dụng 10% theo yêu cầu; kế toán xác nhận cách
  xuất hóa đơn và quy tắc làm tròn. \|

| 12 \| Đơn vị diện tích phòng nhỏ \| Xác nhận thông tin 25 m² (người
  dùng nhập 25m3). \|

| 13 \| Xem phòng, đặt phòng, xem giờ miễn phí, lịch sử, hủy theo chính
  sách. đặt phòng vượt giờ miễn phí \| Xác định giá áp dụng, VAT và quy
  trình thanh toán phần vượt. \|

| 14 \| Thông tin xuất hóa đơn \| Xác định có bắt buộc lấy tên công ty,
  mã số thuế, địa chỉ ngay khi đặt hay không. \|

## 18. HƯỚNG DẪN CHO DEVELOPER / AI CODING

Tài liệu này là đặc tả nghiệp vụ đầu vào, không phải thiết kế công nghệ
cuối cùng. Developer/AI Coding cần thực hiện theo thứ tự:

-   Đọc toàn bộ tài liệu và liệt kê các điểm chưa rõ; không tự suy diễn
    chính sách còn mở.

-   Thiết kế luồng người dùng riêng cho khách thuê và khách bên ngoài
    nhưng dùng chung lõi quản lý phòng/lịch.

-   Thiết kế database và quan hệ dữ liệu; đặc biệt là snapshot giá, VAT,
    payment ledger và credit transaction ledger.

-   Xây dựng API kiểm tra lịch trống và tạo booking có cơ chế chống đặt
    trùng đồng thời.

-   Xây dựng bộ máy tính giá theo khung giờ, gói dịch vụ, VAT và tiền
    cọc.

-   Xây dựng giao diện khách hàng, giao diện lễ tân/Admin và thông báo
    email/app.

-   Viết test cho các trường hợp bình thường, trùng lịch, thanh toán
    chậm, hủy trước/sau 12 giờ, no-show, dùng hết/thiếu giờ miễn phí và
    thay đổi bảng giá.

-   Chỉ triển khai các chính sách còn mở sau khi chủ nghiệp vụ xác nhận.

Nguyên tắc bắt buộc: không hard-code giá, VAT, tỷ lệ cọc, giờ hoạt động,
thời gian giữ chỗ hoặc quyền lợi miễn phí; tất cả phải có cấu hình và
phân quyền quản trị phù hợp.

## 19. KẾT LUẬN

Module đặt phòng họp cần quản lý xuyên suốt từ tra cứu phòng, kiểm tra
lịch, chọn gói dịch vụ, tính giá chưa VAT, cộng VAT 10%, tính cọc 30%
trên tổng đã VAT, xác minh thanh toán, xác nhận lịch, vận hành sử dụng
phòng và đối soát sau cuộc họp. Đối với khách thuê, hệ thống phải quản
lý quyền lợi giờ miễn phí theo hợp đồng bằng sổ giao dịch cộng/trừ minh
bạch.

Trước khi đưa vào phát triển chính thức, chủ nghiệp vụ cần xác nhận các
nội dung tại Mục 17. Sau đó BA/Developer cập nhật tài liệu thành phiên
bản được duyệt và dùng làm căn cứ triển khai, kiểm thử, nghiệm thu.
