package vn.foffice.backend.access;

import vn.foffice.backend.access.dto.AccessDtos.Member;
import vn.foffice.backend.access.dto.LinkDto;
import vn.foffice.backend.users.dto.UserReqDto;

import java.util.UUID;

public interface IMemberService {
    Member create(UUID actor,UUID contract,UserReqDto request);
    Member link(UUID actor,UUID contract,LinkDto request);
    Member reissue(UUID actor,UUID contract,UUID member);
}
