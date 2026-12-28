# 01 · Tài khoản và phân quyền

Mục tiêu xác định khách thực sự sử dụng phòng, người thao tác và phạm vi tòa nhà. Áp dụng [00](00-contract.md). Dùng users và JWT hiện có. POST /api/user đang thuộc nhóm yêu cầu đăng nhập, cần điểm đăng ký công khai riêng.

## API

```text
Role = EXTERNAL|TENANT|RECEPTION|MANAGER|ADMIN
Scope = {buildingId:u,name:s,zone:s,roles:[Role],contractIds:[u]}
GET /me → {userId:u,fullName?:s,email?:s,scopes:[Scope]}
POST /registrations {username:s,password:s,email:s,fullName:s} → 201 {userId:u}
GET /accounts?buildingId:u&q:s → Page<Account>
Account = Entity + {username:s,fullName?:s,email?:s,active:b,changePassword:b,scopes:[Scope]}
PUT /accounts/{id} {active:b,grants:[Grant]} → Account
Grant = {buildingId:u,roles:[Role]}
```

- Đăng ký theo validation mật khẩu của hệ thống tài khoản, email hợp lệ, trùng username trả 409 USERNAME_TAKEN. Chỉ tạo EXTERNAL, không nhận role từ client. Sau đó dùng /api/auth/login, /api/auth/refresh-token, /api/auth/logout hiện có (POST). Không trả hoặc ghi log mật khẩu.
- EXTERNAL xem tòa có phòng mở bán. TENANT suy ra từ liên kết hợp đồng 05, không cấp qua grants. Một user có thể chọn luồng ngoài hoặc hợp đồng của mình, không tự gán quyền lợi. BE kiểm tra lại active, quyền theo tòa và chủ sở hữu từng lần. Tài khoản khóa không được thao tác.
- RECEPTION, MANAGER, ADMIN tra cứu q theo username/email chính xác để đặt hộ hoặc quản trị. Chỉ trả scope tòa được phép xem. Chỉ ADMIN hệ thống thay toàn bộ grants và trạng thái, không thay hợp đồng. Chặn khóa hoặc gỡ Admin cuối cùng (409 LAST_ADMIN).
- Khách chỉ thấy đơn, tiền và thông báo của mình, giờ theo hợp đồng liên kết. RECEPTION xử lý đơn, xác minh, vận hành và gửi lại thông báo. MANAGER quản lý lịch khóa, hợp đồng, điều chỉnh giờ, duyệt/từ chối và báo cáo. ADMIN quản trị cấu hình, quyền và lịch khóa. Quyền vận hành bổ sung cần gán vai trò tương ứng. BE ghi actorId riêng với customerId khi đặt hộ.

## Nghiệm thu

Thay ID đơn sang khách khác trả 404. Lễ tân tòa A không tìm được khách riêng tòa B. Đăng ký gửi roles trả 400. Hết hợp đồng không thể dùng giờ mới dù token cũ còn hạn.

## ACCT-01 · Tạo tài khoản khách từ hợp đồng

ADMIN hệ thống thao tác ở mọi tòa. MANAGER chỉ thao tác tại tòa được phân công. Chức năng này không cấp quyền sửa điều khoản hợp đồng cho ADMIN hoặc quản trị tài khoản toàn hệ thống cho MANAGER. RECEPTION và khách không được gọi các API quản trị dưới đây.

### Màn hình và thao tác FE

1. **Quản trị → Tài khoản khách thuê → Chọn hợp đồng**. Chọn tòa từ /me, nhập số hợp đồng để tìm chính xác hoặc để trống để phân trang. Hiển thị số hợp đồng, tên khách thuê, ngày hiệu lực, ngày hết hiệu lực và trạng thái. Không có kết quả thì hiển thị “Không tìm thấy hợp đồng” và cho sửa bộ lọc. MANAGER có thể đi thẳng từ chi tiết hợp đồng [05](05-credits.md).
2. **Hợp đồng → Tài khoản khách**. Hiển thị thông tin hợp đồng chỉ đọc, danh sách họ tên, tên đăng nhập, email, trạng thái liên kết, ngày thêm. Khi danh sách trống vẫn cho thêm nếu canAdd. Nếu bị khóa, hiển thị lý do từ blockedReason. Luôn giữ rõ số hợp đồng và tòa trên hộp thoại.
3. **Thêm tài khoản → Tạo mới**. Nhân viên kiểm tra thông tin và chọn “Tạo tài khoản”. Không có ô mật khẩu hay tùy chọn bỏ qua đổi mật khẩu. Khóa nút trong khi gửi. Khi nhận 201 tải lại danh sách, hiển thị “Cần đổi mật khẩu” nếu changePassword=true. Hiển thị riêng trạng thái chuyển mật khẩu tạm và cho cấp lại khi gửi lỗi.
4. **Thêm tài khoản → Liên kết tài khoản có sẵn**. Nhập chính xác email và tên đăng nhập của khách, xác nhận hợp đồng trước khi lưu. Không tự liên kết khi trùng email. Không cho sửa hồ sơ hoặc mật khẩu của tài khoản cũ. Thành công hiển thị LINKED và tải lại danh sách.
5. **Khách đăng nhập lần đầu**. Chuyển thẳng đến màn hình đổi mật khẩu bắt buộc theo ACCT-02. Không có nút bỏ qua.

|Trường tạo mới|Nguồn và kiểm tra|
|---|---|
|Hợp đồng, khách thuê, tòa|Chỉ đọc từ context. BE lấy từ contractId trên path|
|Họ tên người sử dụng|Bắt buộc, 1–100 ký tự sau trim. Không lấy tên công ty làm tên cá nhân|
|Email|Gợi ý contactEmail của hồ sơ thuê, cho sửa, bắt buộc đúng định dạng, tối đa 100 ký tự. Nhân viên xác nhận đúng email người sử dụng|
|Tên đăng nhập|Bắt buộc, 1–50 ký tự sau trim, theo quy tắc tài khoản hiện có|

### API contract

Áp dụng [00](00-contract.md). Các API quản lý tài khoản theo hợp đồng yêu cầu ADMIN hoặc MANAGER đúng phạm vi.

```text
Context = Entity + {buildingId:u,number:s,tenantId:u,tenantName:s,contactEmail:s,validFrom:d,validTo?:d,active:b,canAdd:b,blockedReason?:s}
Member = Entity + {contractId:u,userId:u,fullName?:s,username:s,email:s,state:LINKED,accountActive:b,changePassword:b,createdAt:t,deliveryStatus?:QUEUED|SENT|FAILED}
NewCustomer = {fullName:s,username:s,email:s}
ExistingCustomer = {username:s,email:s}
GET /account-contracts?buildingId:u&number?:s → Page<Context>
GET /contracts/{id}/account-context → Context
GET /contracts/{id}/accounts → Page<Member>
POST /contracts/{id}/accounts NewCustomer → 201 Member
POST /contracts/{id}/accounts/link ExistingCustomer → 201 Member
POST /contracts/{id}/accounts/{memberId}/reissue-password {} → Member

```

Context.id là contractId, version là phiên bản hợp đồng. Member.id là memberId của liên kết, khác userId. Tạo và liên kết gửi If-Match theo Context, cấp lại theo Member. Kích hoạt dùng token một lần thay If-Match. Sau 412 tải lại context và danh sách trước khi xác nhận lại.

Ví dụ tạo mới với POST /api/meeting/v1/contracts/00000000-0000-4000-8000-000000000010/accounts, If-Match "3" và Idempotency-Key riêng.

```json
{"fullName":"Nguyễn An","username":"nguyen.an","email":"an@example.org"}
```

```json
{
  "status":201,"message":"create success",
  "data":{
    "id":"00000000-0000-4000-8000-000000000011","version":1,
    "contractId":"00000000-0000-4000-8000-000000000010",
    "userId":"00000000-0000-4000-8000-000000000012",
    "fullName":"Nguyễn An","username":"nguyen.an","email":"an@example.org",
    "state":"LINKED","accountActive":true,"changePassword":true,
    "deliveryStatus":"QUEUED","createdAt":"2027-01-04T08:00:00+07:00"
  }
}
```

### Quy tắc BE và lỗi

- Đề xuất chỉ cho thêm, cấp lại mật khẩu khi hồ sơ và hợp đồng active, ngày địa phương thuộc [validFrom,validTo). Nếu không đủ điều kiện trả canAdd=false, blockedReason là TENANT_INACTIVE hoặc CONTRACT_INELIGIBLE theo thứ tự kiểm tra. Lệnh ghi kiểm tra lại sau khóa, trả 422 cùng mã. Hợp đồng hoặc liên kết ngoài phạm vi trả 404. Sai vai trò trả 403.
- Tạo mới ghi app_users với vai trò cơ sở USER, changePassword=true. BE tự sinh mật khẩu tạm ngẫu nhiên riêng cho từng tài khoản, lưu qua PasswordEncoder. Ghi liên kết contractId + userId duy nhất, audit người thao tác và yêu cầu chuyển mật khẩu trong cùng giao dịch. Không nhận password, changePassword, roles, grants, tenantId hoặc userIds từ FE. Không cấp giờ mới. Không ghi mật khẩu hoặc token vào audit, log hay phản hồi quản trị.
- Kiểm tra duy nhất username và email theo cùng quy tắc với đăng ký công khai, kể cả khi tạo đồng thời. Trả 409 USERNAME_TAKEN hoặc EMAIL_TAKEN, giữ form để sửa hoặc chuyển sang liên kết. Không tạo tài khoản mồ côi khi ghi liên kết thất bại.
- Liên kết có sẵn yêu cầu cả hai trường khớp cùng tài khoản khách đang hoạt động, không có quyền nhân viên. Không khớp hoặc không đủ điều kiện trả 422 ACCOUNT_NOT_ELIGIBLE. Trùng liên kết trả 409 ALREADY_LINKED. Không thay quyền khác của user. Việc tra khớp thực hiện trong BE, không mở rộng kết quả GET /accounts sang tòa khác.
- Chuyển mật khẩu tạm qua email đã xác nhận ở bước tạo. Hàng đợi chỉ lưu bí mật dưới dạng mã hóa, xóa sau khi gửi hoặc khi cấp lại. Không lưu nội dung thư trong nhật ký. Nếu gửi lỗi, chuyển FAILED. Đối với mật khẩu tạo tài khoản lần đầu, chỉ cho nhân viên cấp lại khi FAILED, tài khoản chưa bị khóa và changePassword=true, nếu sai trả 409 INVALID_STATE. Khóa user, sinh mật khẩu tạm mới, vô hiệu mật khẩu và phiên cũ, tăng version, chuyển QUEUED. Không tạo user mới.
- Liên kết tài khoản đã có không đặt lại mật khẩu hoặc thay đổi changePassword. LINKED chỉ mô tả quan hệ với hợp đồng. Quyền thao tác còn phụ thuộc ACCT-02.
- /me chỉ trả quyền TENANT và contractIds từ liên kết LINKED còn đủ điều kiện. Đọc lại quyền khi hợp đồng hết hạn hoặc tài khoản bị khóa. Không suy ra quyền từ email, tenantId hoặc một hợp đồng khác cùng hồ sơ.

### Nghiệm thu bổ sung

|Ca kiểm thử|Kết quả bắt buộc|
|---|---|
|ADMIN chọn hợp đồng từ danh sách, MANAGER mở từ 05|Cùng context, cùng danh sách, cùng quy tắc thêm|
|MANAGER thay contractId sang tòa khác|404, không tạo user, liên kết hoặc email|
|Tạo mới và gửi lại request cùng key|Một user, một liên kết, một lần cấp mật khẩu ban đầu|
|Gửi lỗi rồi cấp lại|Không tạo user mới, mật khẩu cũ mất hiệu lực, mật khẩu mới vẫn buộc đổi|
|Liên kết khách có sẵn với hợp đồng A, cùng hồ sơ có B|Đăng nhập cũ vẫn dùng được, chỉ có thêm A, không thấy số dư B|
|Hai tài khoản cùng hợp đồng|Cùng số dư theo 05, không phát sinh GRANT khi thêm người|
|Hợp đồng hết hạn giữa lúc mở form và lưu|422 CONTRACT_INELIGIBLE, không ghi dữ liệu|

## ACCT-02 · Bắt buộc đổi mật khẩu do hệ thống cấp

Đã duyệt việc gửi mật khẩu tạm qua email và chỉ cấp changeToken khi đăng nhập bằng mật khẩu tạm. Áp dụng cả khi cấp lại do quên mật khẩu (ACCT-04) và cho mọi tài khoản tạo mới bởi ADMIN hoặc MANAGER, kể cả qua đường tạo khác như POST /api/user. Không cho phép dùng đường tạo chung để tự chọn mật khẩu hoặc tắt cờ. Khách tự đăng ký đặt changePassword=false. Cờ thuộc app_users, áp dụng cho toàn bộ vai trò và tòa nhà của tài khoản.

### Hợp đồng xác thực

Các đường dẫn dưới đây là đường dẫn tuyệt đối. Dùng BaseResponse và ProblemDetail theo 00. Mở rộng phản hồi đăng nhập hiện có thành hai trường hợp phân biệt bằng changePassword.

```text
POST /api/auth/login {username:s,password:s}
  200 {changePassword:true,changeToken:s,expiresAt:t}
  200 {changePassword:false,accessToken:s,username:s,fullName?:s,role:s}
POST /api/auth/change-initial-password {changeToken:s,currentPassword:s,newPassword:s}
  200 {changePassword:false}
```

1. Xác thực tên đăng nhập và mật khẩu như hiện tại, từ chối tài khoản khóa hoặc đã xóa. Nếu changePassword=true, chỉ trả changeToken ngắn hạn dùng một lần, gắn với user và phiên bản mật khẩu. Không cấp accessToken hoặc refresh token, xóa cookie refresh_token cũ. Token đổi mật khẩu không hợp lệ làm Bearer cho bất kỳ API nào.
2. FE kiểm tra cờ trước khi khởi tạo ứng dụng, xóa phiên nghiệp vụ cũ, giữ changeToken trong bộ nhớ. Màn hình chỉ có mật khẩu hiện tại, mật khẩu mới, xác nhận mật khẩu mới, nút “Đổi mật khẩu” và “Thoát”. Không gọi /me hay tải dữ liệu nền. Xác nhận phải khớp, không gửi trường xác nhận lên BE. Thoát, tải lại trang hoặc mất token thì đăng nhập lại, cờ vẫn bật.
3. API đổi mật khẩu xác thực bằng changeToken và mật khẩu hiện tại, không cần phiên nghiệp vụ. BE lấy user từ token, khóa và đọc lại tài khoản, kiểm tra trạng thái, cờ, hạn, phiên bản mật khẩu và mật khẩu hiện tại. Mật khẩu mới phải khác mật khẩu tạm và đạt chính sách hệ thống. Sai mật khẩu hiện tại trả 400 CURRENT_PASSWORD_INVALID, trùng trả 422 PASSWORD_UNCHANGED, không đạt trả 422 PASSWORD_POLICY_VIOLATION. Token hết hạn, đã dùng hoặc bị thu hồi trả 401 INVALID_CHANGE_TOKEN. Mọi lỗi giữ nguyên trạng thái tài khoản.
4. Trong một giao dịch lưu mật khẩu mới qua PasswordEncoder, đặt changePassword=false, vô hiệu mọi token đổi mật khẩu và phiên cũ của user. Chỉ một yêu cầu đồng thời được thành công. Ghi audit kết quả, không lưu bí mật. FE xóa dữ liệu tạm và yêu cầu đăng nhập lại bằng mật khẩu mới. Chỉ nhánh changePassword=false được cấp phiên thông thường và cookie refresh_token.
5. BE kiểm tra cờ hiện hành tại lớp bảo mật chung trước mọi thao tác cần authorization, kể cả đọc, ghi, quản trị và các API ngoài module đặt phòng. Không chỉ dựa vào claim JWT hoặc điều hướng FE. Phiên cũ còn xác thực được nhưng cờ bật trả 403 PASSWORD_CHANGE_REQUIRED, không thực thi handler. Refresh không được cấp phiên mới khi cờ bật, trả cùng lỗi và xóa cookie. Token sai hoặc đã thu hồi trả 401. Đăng nhập, đổi mật khẩu bằng token chuyên biệt và đăng xuất là các thao tác xác thực, không cấp quyền nghiệp vụ.
6. Khi nhận 403 PASSWORD_CHANGE_REQUIRED, FE dừng các yêu cầu đang chờ, xóa phiên, không tự refresh hoặc phát lại yêu cầu. Nếu không còn changeToken hợp lệ thì quay về đăng nhập để bắt đầu luồng đổi mật khẩu.

### Nghiệm thu

- Tạo qua ADMIN và MANAGER đều nhận changePassword=true. Gửi kèm password hoặc changePassword=false trong NewCustomer trả 400.
- Đăng nhập đúng mật khẩu tạm không nhận phiên nghiệp vụ. Đóng màn hình rồi đăng nhập lại vẫn bắt buộc đổi.
- Dùng JWT cũ còn hợp lệ khi cờ bật để gọi /me, đọc số dư, tạo đơn, gọi API quản trị hoặc refresh đều bị chặn, không phát sinh dữ liệu nghiệp vụ. Dùng changeToken thay JWT bị từ chối.
- Đổi lỗi hoặc dùng lại mật khẩu tạm không mở quyền. Đổi thành công thì mật khẩu tạm, token đổi và phiên cũ mất hiệu lực. Đăng nhập bằng mật khẩu mới nhận đúng quyền theo hợp đồng.

## ACCT-03 · Chủ động đổi mật khẩu

Áp dụng cho mọi vai trò đã đăng nhập với changePassword=false. Chỉ được đổi mật khẩu của chính mình. Người đang dùng mật khẩu tạm đi theo ACCT-02.

### Màn hình Tài khoản → Bảo mật → Đổi mật khẩu

- Ba ô bắt buộc gồm mật khẩu hiện tại, mật khẩu mới và xác nhận mật khẩu mới. Mặc định che nội dung, cho phép hiện từng ô. Không tự trim mật khẩu. Hai ô mới phải khớp và khác mật khẩu hiện tại. FE chỉ gửi hai trường trong contract.
- “Hủy” xóa form và quay lại trang tài khoản. “Lưu thay đổi” khóa nút khi chờ phản hồi. Hiển thị lỗi tại ô tương ứng. Thành công xóa dữ liệu nhạy cảm và phiên cục bộ, thông báo “Đã đổi mật khẩu. Vui lòng đăng nhập lại trên các thiết bị.”
- Nếu quên mật khẩu hiện tại, cho phép đăng xuất và mở ACCT-04.

### API và xử lý BE

```text
POST /api/auth/change-password
Authorization: Bearer <accessToken>
Body = {currentPassword:s,newPassword:s}
200 data = {changePassword:false,loginRequired:true}
```

1. Endpoint bắt buộc JWT dù cùng tiền tố với login. Lấy user từ phiên, từ chối userId trong body. Trả 401 nếu phiên không hợp lệ, 403 PASSWORD_CHANGE_REQUIRED nếu cờ đang bật.
2. Khóa và đọc lại user, kiểm tra phiên, mật khẩu hiện tại và chính sách mật khẩu mới. Dùng cùng mã lỗi 400 CURRENT_PASSWORD_INVALID, 422 PASSWORD_UNCHANGED và 422 PASSWORD_POLICY_VIOLATION như ACCT-02. Lỗi không đổi mật khẩu hay hủy phiên hợp lệ.
3. Lưu mật khẩu qua PasswordEncoder, giữ changePassword=false, thu hồi phiên trên mọi thiết bị theo quy tắc chung bên dưới. Xóa cookie refresh_token. Không gửi mật khẩu mới qua email.

## ACCT-04 · Quên mật khẩu và cấp lại mật khẩu tạm

Dành cho mọi tài khoản đang hoạt động có email đăng ký, kể cả người bị mất mật khẩu tạm. Không cần JWT hay hợp đồng còn hạn. Không thay đổi quyền, liên kết hợp đồng hoặc mở khóa tài khoản.

**Quy tắc đã duyệt.** Sau khi xác minh, hệ thống cấp và gửi mật khẩu tạm qua email như lần đầu, bật changePassword=true và bắt buộc hoàn thành ACCT-02. Bước xác minh bằng mã email trước khi cấp lại là thiết kế đề xuất.

### Màn hình và API

1. **Đăng nhập → Quên mật khẩu**. Nhập email bắt buộc, đúng định dạng, tối đa 100 ký tự. Chọn “Gửi mã xác minh”. FE chuyển sang màn hình nhập mã sau 202 và hiển thị “Nếu tài khoản đủ điều kiện, bạn sẽ nhận được mã xác minh qua email.”
2. **Xác minh email**. Nhập mã dạng chuỗi để giữ số 0 đầu. Cho phép dán mã, sửa email hoặc gửi lại sau thời gian chờ. “Gửi lại mã” gọi lại API yêu cầu với key mới và thay requestId. “Xác nhận cấp lại” cảnh báo mật khẩu cũ và các phiên đang dùng sẽ mất hiệu lực.
3. **Kiểm tra email**. Sau xác nhận thành công, FE xóa mã, phiên cũ và chuyển về đăng nhập. Hiển thị “Hệ thống đang gửi mật khẩu tạm. Hãy đăng nhập bằng mật khẩu này để đổi sang mật khẩu riêng.” Nếu không nhận được, cho phép thực hiện lại ACCT-04 sau thời gian chờ.

```text
POST /api/auth/forgot-password
Body = {email:s}
202 data = {requestId:u,expiresAt:t,resendAfterSeconds:i}

POST /api/auth/forgot-password/confirm
Body = {requestId:u,code:s}
202 data = {deliveryStatus:QUEUED,changePassword:true,loginRequired:true}
```

Hai API công khai. Mọi POST mới ở ACCT-03/04 dùng Idempotency-Key theo 00. Với yêu cầu công khai, phạm vi key gồm endpoint và key UUID. Không lưu body chứa mật khẩu hoặc mã xác minh trong bản ghi chống trùng. HTTP 202 là đã tiếp nhận, chưa xác nhận thư đến hộp thư.

### Quy tắc BE

- **Yêu cầu mã.** Email sai định dạng trả 400 INVALID_INPUT. Với email hợp lệ luôn trả cùng cấu trúc, thông báo và thời gian xử lý tương đương kể cả khi không tìm thấy tài khoản, bị khóa hoặc đã xóa. Chỉ gửi mã cho tài khoản đủ điều kiện đến địa chỉ đã lưu. Không thay đổi mật khẩu, cờ hay phiên ở bước này.
- **Xác minh.** Sinh mã ngẫu nhiên dùng một lần, lưu dạng băm gắn với requestId, user, email, phiên bản mật khẩu và thời hạn. Mã mới thay mã cũ. Cấu hình độ dài mã, hạn dùng, số lần thử, khoảng gửi lại và giới hạn theo IP/email. Sai mã, mã đã dùng, hết hạn, yêu cầu không hợp lệ hoặc tài khoản không còn đủ điều kiện trả 400 INVALID_RECOVERY_CODE. Quá giới hạn trả 429 RATE_LIMITED với Retry-After tính bằng giây. Không khóa tài khoản do yêu cầu khôi phục.
- **Cấp lại.** Khóa user và yêu cầu, kiểm tra lại điều kiện và mã. Trong một giao dịch tiêu thụ mã, sinh mật khẩu tạm mới, lưu bản băm, bật changePassword=true, thu hồi các phiên và ghi outbox gửi mật khẩu theo ACCT-01. Xóa cookie refresh_token. Không nhận email thay thế, mật khẩu mới hay userId ở bước xác nhận. Không cấp token đăng nhập. Nếu giao dịch lỗi, rollback toàn bộ.
- **Gửi thư.** Mã xác minh và mật khẩu tạm nằm trong hai thư riêng. Gửi lỗi sau commit thì giữ cờ bắt buộc đổi, thử gửi lại cùng mật khẩu theo chính sách hàng đợi. Bỏ thư cũ nếu phiên bản mật khẩu đã thay đổi. Nếu hết lượt gửi, khách có thể xác minh lại từ đầu. Không dùng API cấp lại của nhân viên cho yêu cầu quên mật khẩu.
- **Đăng nhập lại.** Mật khẩu cũ mất hiệu lực. Mật khẩu tạm chỉ nhận changeToken. Dùng POST /api/auth/change-initial-password theo ACCT-02 để đặt mật khẩu riêng. Chỉ sau khi đổi thành công và đăng nhập lại mới có quyền thao tác.

### Nhất quán phiên và nghiệm thu ACCT-02 đến ACCT-04

Mỗi lần thay mật khẩu tăng phiên bản thông tin xác thực của user, vô hiệu JWT cũ bằng kiểm tra phiên bản tại BE, thu hồi refresh token, changeToken và yêu cầu khôi phục trước đó. Ghi audit sự kiện, thời điểm, kết quả, không ghi bí mật. Yêu cầu lặp cùng key và nội dung không sinh thêm mật khẩu hay email. Với xác nhận đã xử lý, key khác và cùng mã đã dùng phải bị từ chối.

|Ca kiểm thử|Kết quả|
|---|---|
|Nhập sai mật khẩu hiện tại, mật khẩu mới trùng hoặc xác nhận lệch|Không thay mật khẩu, FE không gửi nếu xác nhận lệch|
|Đổi chủ động thành công khi đăng nhập hai thiết bị|Cả hai phiên mất hiệu lực, đăng nhập bằng mật khẩu mới không bị yêu cầu đổi tiếp|
|Yêu cầu quên mật khẩu với email có hoặc không có tài khoản|Cùng phản hồi 202, mật khẩu và phiên đang dùng vẫn hợp lệ|
|Mã sai, hết hạn, bị thay thế hoặc email tài khoản đã đổi|Không cấp mật khẩu tạm, không hủy phiên|
|Hai lần xác nhận đồng thời cùng mã|Chỉ cấp một mật khẩu tạm, một yêu cầu gửi thư|
|Xác minh thành công rồi thoát màn hình bắt buộc đổi|Cờ vẫn bật, không gọi được API nghiệp vụ cho đến khi hoàn thành ACCT-02|
|Đổi mật khẩu chủ động khi còn mã khôi phục|Mã cũ không thể cấp lại mật khẩu|

Tham khảo [OWASP Forgot Password Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html) về xác minh và giới hạn yêu cầu. OWASP khuyến cáo tránh gửi mật khẩu qua email. Phương án đã duyệt có rủi ro người có quyền đọc hộp thư sử dụng mật khẩu tạm trước chủ tài khoản.
