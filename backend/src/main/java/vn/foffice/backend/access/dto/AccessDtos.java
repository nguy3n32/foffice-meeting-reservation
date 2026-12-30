package vn.foffice.backend.access.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AccessDtos {
    private AccessDtos() {}
    public record Scope(UUID buildingId,String name,String zone,Set<String> roles,List<UUID> contractIds) {}
    public record Me(UUID userId,String fullName,String email,List<Scope> scopes) {}
    public record Context(UUID id,long version,UUID buildingId,String number,UUID tenantId,String tenantName,
                          String contactEmail,LocalDate validFrom,LocalDate validTo,boolean active,
                          boolean canAdd,String blockedReason) {}
    public record Member(UUID id,long version,UUID contractId,UUID userId,String fullName,String username,String email,
                         String state,boolean accountActive,boolean changePassword,Instant createdAt,String deliveryStatus) {}
}
