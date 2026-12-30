# B02 · Mô hình PostgreSQL và migration

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B01](B01-nen-tang.md)
- **Phạm vi** 01, 05 · user, scope, membership, credential

## Quan hệ bước

```mermaid
flowchart LR
B01 --> B02
B02 --> B03
```

## Tệp thực tế

M/V3__access_accounts.sql, M/V4__access_contracts.sql, M/V5__access_credentials.sql, M/V6__access_operations.sql, users/entity/AppUser.java, users/AppUserRepository.java, users/dto/UserMapper.java.

Kiểm tra bằng Flyway V2 → V6 và DB trống. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo M/V3__access_accounts.sql, M/V4__access_contracts.sql, M/V5__access_credentials.sql, M/V6__access_operations.sql. Sửa users/entity/AppUser.java, users/dto/UserMapper.java, users/AppUserRepository.java, config/ApplicationInitConfig.java. Tạo T/access/AccessMigrationTest.java.

## Trình tự thực hiện

1. V3 thêm active boolean mặc định true, version bigint @Version và credential_version bigint mặc định 0 vào app_users. Giữ change_password, deleted_at, role_id. Dữ liệu đã xóa không được active. Kiểm tra trùng lower(trim(username/email)), role_name và user thiếu role trước unique index, báo để xử lý, không tự gộp. Giữ USER/ADMIN qua AppRole. Bỏ qua field quản trị khi map DTO. Bootstrap không khôi phục quyền đã gỡ.
2. V4 đề xuất bảng dùng chung buildings(id,name,zone), tenants(id,building_id,name,contact_email,active), contracts(id,building_id,tenant_id,number,valid_from,valid_to,active), room_sale theo nguồn 02. FK ghép tenant_id/building_id, unique building_id/number. Chưa có 02 thì dùng cổng kiểm tra mở bán B08, không tạo bảng room_sale giả. Thêm account_grants(user_id,building_id,role) unique bộ ba, role MANAGER hoặc RECEPTION. contract_members(id,contract_id,user_id,version) unique cặp. Index user_id. 05 mở rộng plan_id và roomIds sau.
3. V5 tạo credential_challenges(id,user_id,purpose,digest,credential_version,email_key,expires_at,attempts,consumed_at), purpose CHANGE/RECOVERY, unique digest cho CHANGE, index hạn và user. Thêm access_limits(bucket_key,window_start,hits) unique key và cửa sổ. Không lưu OTP rõ.
4. V6 access_commands(scope,key,fingerprint,http_status,result_json,expires_at) unique scope/key. access_audit(id,actor_id,target_id,building_id,action,request_id,outcome,at) cho phép actor/tòa trống khi công khai. credential_mail(id,user_id,member_id,challenge_id,credential_version,kind,ciphertext,key_id,status,attempts,next_at,lease_until) index status/next_at. FK tùy loại thư. Thêm version, audit fields theo 00 cho bản ghi nghiệp vụ. Dùng timestamptz cho thời điểm mới, date cho hiệu lực.
5. Chạy Flyway trên DB rỗng và bản sao schema V2 có dữ liệu test. V1 có DROP nên không replay trên DB đang dùng. Đối chiếu mapping JPA, JDBC và câu INSERT trong RefreshTokenTest.

## Luồng xử lý

```mermaid
flowchart TD
U[app_users] --> G[account_grants] --> B[buildings]
U --> M[contract_members] --> C[contracts] --> T[tenants] --> B
U --> R[refresh_tokens]
U --> H[credential_challenges] --> O[credential_mail]
```

## Mẫu triển khai

```sql
ALTER TABLE app_users
    ADD COLUMN active boolean NOT NULL DEFAULT true,
    ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN credential_version bigint NOT NULL DEFAULT 0;
CREATE UNIQUE INDEX ux_users_email_ci ON app_users(lower(trim(email)))
    WHERE email IS NOT NULL;
```

## Kiểm tra và hoàn tất

- [x] Xác nhận migration bảo toàn hash, cờ, role và token cũ. DB chặn trùng khác hoa thường, membership trùng và hợp đồng sai tòa.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
