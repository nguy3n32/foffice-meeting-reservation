package vn.foffice.backend.auth;

import vn.foffice.backend.auth.dto.ChangeRequiredDto;
import vn.foffice.backend.users.entity.AppUser;

import java.util.UUID;

public interface ICredentialService {
    ChangeRequiredDto challenge(AppUser user);
    void temporary(AppUser user, UUID member, String kind);
    void replace(AppUser user, String password, boolean temporary);
    void queue(AppUser user, UUID member, UUID challenge, String kind, String value);
    void validate(String raw);
}
