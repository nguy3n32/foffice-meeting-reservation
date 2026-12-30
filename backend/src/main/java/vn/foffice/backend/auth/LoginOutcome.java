package vn.foffice.backend.auth;

import vn.foffice.backend.auth.dto.ChangeRequiredDto;

public sealed interface LoginOutcome permits SessionTokens, LoginOutcome.Required {
    record Required(ChangeRequiredDto data) implements LoginOutcome {}
}
