# B10 · Tạo, liên kết và cấp lại theo hợp đồng

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B09](B09-quan-tri.md)
- **Phạm vi** ACCT-01 · POST /contracts/{id}/accounts, /accounts/link và /accounts/{memberId}/reissue-password dưới cùng hợp đồng

## Quan hệ bước

```mermaid
flowchart LR
B09 --> B10
B10 --> B11
```

## Tệp thực tế

access/IMemberService.java, access/dto/LinkDto.java, access/impl/MemberController.java, access/impl/MemberServiceImpl.java.

Kiểm tra bằng Member, gửi lại và rollback JAR. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo access/{IMemberContract,IMemberService,MemberRepository}.java, access/impl/{MemberController,MemberServiceImpl}.java, access/dto/{NewCustomerDto,ExistingCustomerDto}.java, T/access/ContractMemberTest.java. Tái sử dụng MemberDto B08 và factory B09.

## Trình tự thực hiện

1. Mọi đường dẫn bắt đầu /api/meeting/v1/contracts/{id}/accounts. Guard ADMIN/MANAGER, kiểm contractId và tòa bằng B08. Trong B03 khóa contract, đọc lại tenant, quyền, ngày hiệu lực và version. 422 theo blockedReason. Không nhận userIds, grants, password, tenantId, changePassword.
2. POST gốc lấy fullName, username, email theo 01. Tạo USER active và liên kết, issueTemporary TEMP_INITIAL đúng một lần trong cùng giao dịch. Liên kết bằng UUID mới, trả 201 Member với state LINKED, changePassword=true, deliveryStatus QUEUED. Không phát sinh GRANT, không thay contract.version chỉ vì thêm thành viên.
3. POST /link tìm nội bộ bằng username VÀ email cùng khớp. Khóa user và kiểm lại active, chưa xóa, không ADMIN, không grant nhân viên ở bất kỳ tòa. Sai trả 422 ACCOUNT_NOT_ELIGIBLE, trùng cặp 409 ALREADY_LINKED. Trả 201 Member, giữ cờ, mật khẩu và quyền khác. Không gửi thư.
4. POST /{memberId}/reissue-password body {} dùng version Member. Ràng buộc id và contract_id, khóa user rồi member, kiểm lại TEMP_INITIAL mới nhất FAILED, đúng credentialVersion, active, cờ bật. Không thỏa trả 409 INVALID_STATE. Cấp mới, tăng version Member, trả 200. Worker B04 cũng khóa theo thứ tự này khi đổi trạng thái. Tránh staff cấp lại mật khẩu khôi phục.
5. Theo dõi thay đổi user làm đổi DTO Member qua kiểm trạng thái trực tiếp dưới khóa. Audit actor riêng với target. Test lỗi giữa tạo user và ghi member bằng injection rollback.

## Luồng xử lý

```mermaid
flowchart TD
A[Kiểm contract] --> B{Lệnh}
B -->|Tạo| C[User mới và membership] --> D[Thư mật khẩu]
B -->|Link| E[Kiểm user có sẵn] --> F[Chỉ thêm membership]
B -->|Cấp lại| G[Kiểm FAILED và version] --> D
D --> H[Commit và trả Member]
F --> H
```

## Mẫu triển khai

```java
int count = jdbc.sql("""
    INSERT INTO contract_members(id, contract_id, user_id, version,
        created_at, updated_at, created_by, updated_by)
    VALUES (?, ?, ?, 0, now(), now(), ?, ?)
    ON CONFLICT (contract_id, user_id) DO NOTHING
    """).params(id, contractId, userId, actor, actor).update();
if (count == 0) throw alreadyLinked();
```

## Kiểm tra và hoàn tất

- [x] Chạy đủ bảy ca ACCT-01. Thêm test version Member cũ, cùng profile hai hợp đồng, resend và đổi mật khẩu đồng thời, rollback không user mồ côi. Kiểm không gọi dịch vụ cấp giờ.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
