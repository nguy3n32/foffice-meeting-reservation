package vn.foffice.backend.users;

import vn.foffice.backend.access.dto.PageResDto;
import vn.foffice.backend.users.dto.AccountDtos.Account;
import vn.foffice.backend.users.dto.AccountDtos.Created;
import vn.foffice.backend.users.dto.AccountDtos.Registration;
import vn.foffice.backend.users.dto.AccountDtos.Update;

import java.util.UUID;

public interface IAccountService {
    Created register(Registration input);
    PageResDto<Account> search(UUID actor, UUID building, String q, int page, int size);
    Account update(UUID actor, UUID target, Update input);
}
