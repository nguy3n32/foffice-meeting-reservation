# B08 · Ngữ cảnh tòa nhà và hợp đồng

Đọc [convention.md](convention.md) trước khi làm. [Bảng tiến độ](index.md).

- **Trạng thái** DONE · kiểm tra cục bộ 28/12/2026
- **Phụ thuộc** [B05](B05-xac-thuc.md)
- **Phạm vi** 01, 05 · GET /me, /account-contracts, /contracts/{id}/account-context, /contracts/{id}/accounts

## Quan hệ bước

```mermaid
flowchart LR
B05 --> B08
B08 --> B09
```

## Tệp thực tế

access/ISaleCatalog.java, access/AccessRepository.java, access/dto/AccessDtos.java, access/impl/AccessQueryController.java.

Kiểm tra bằng registrationAndExistingCustomerScope, managerCreatesAndLinksWithinBuilding. Xem lệnh và phạm vi kiểm chứng tại [bảng bàn giao](index.md#kết-quả-kiểm-tra).

## Tệp dự kiến ban đầu

Tạo access/{IAccessQueryContract,IAccessQueryService,AccessRepository,ISaleCatalog}.java, access/impl/{AccessQueryController,AccessQueryServiceImpl,ScopeResolver}.java, access/dto/{MeDto,ScopeDto,ContextDto,MemberDto}.java, T/access/ScopeResolverTest.java.

## Trình tự thực hiện

1. Lấy userId từ uid đã kiểm. Truy vấn role hệ thống ADMIN, grants theo tòa, membership theo contractId. Dùng ZoneId từ buildings và Clock tính validFrom ≤ today < validTo hoặc cuối trống. TENANT cần hồ sơ và hợp đồng active. EXTERNAL xem tòa mở bán qua ISaleCatalog. Khi 02 chưa có dùng adapter trả tập rỗng có cảnh báo và fixture test, không mở toàn bộ tòa.
2. GET /me trả userId, fullName, email, scopes[{buildingId,name,zone,roles,contractIds}]. Loại trùng theo tòa. ADMIN toàn hệ thống. Dùng resolver này cho kiểm tra lại tại mỗi service. Không coi hasRole là đủ vì converter hiện đọc scope.
3. Ba endpoint còn lại chỉ ADMIN/MANAGER. GET /account-contracts lọc buildingId bắt buộc và number chính xác nếu có. GET context theo id trả id/version của contract và thông tin Tenant, canAdd, blockedReason ưu tiên TENANT_INACTIVE rồi CONTRACT_INELIGIBLE. Cho đọc hợp đồng hết hạn trong phạm vi.
4. GET accounts phân trang member theo hợp đồng, JOIN user, trạng thái giao thư ban đầu mới nhất. Member.id khác userId, state LINKED độc lập changePassword và accountActive. Dùng projection theo DTO 01, không tải hash. Lọc tòa trong SQL trước count. 403 thiếu vai trò, 404 ID ngoài phạm vi.

## Luồng xử lý

```mermaid
flowchart TD
A[uid] --> B[Role và grants]
A --> C[Thành viên và hiệu lực]
A --> D[Phòng mở bán]
B --> E[Scope theo tòa]
C --> E
D --> E
E --> F[me]
E --> G[Tra cứu hợp đồng trong phạm vi]
```

## Mẫu triển khai

```java
LocalDate today = LocalDate.now(clock.withZone(ZoneId.of(zone)));
boolean current = !today.isBefore(validFrom)
        && (validTo == null || today.isBefore(validTo));
```

## Kiểm tra và hoàn tất

- [x] Test hai tòa, hợp đồng cùng tenant, ngày hết hạn đúng nửa đêm địa phương, accountActive khác changePassword, RECEPTION không được đọc context, tổng trang không lộ dữ liệu tòa khác.
- [x] Ghi lệnh test, kết quả và tệp thay đổi vào bảng tiến độ. Đối chiếu tiêu chí chung trong convention.md.
