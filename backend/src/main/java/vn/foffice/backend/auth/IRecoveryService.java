package vn.foffice.backend.auth;

import vn.foffice.backend.auth.dto.RecoveryDtos.Confirm;
import vn.foffice.backend.auth.dto.RecoveryDtos.Request;
import vn.foffice.backend.auth.dto.RecoveryDtos.Result;
import vn.foffice.backend.auth.dto.RecoveryDtos.Ticket;

public interface IRecoveryService {
    Ticket request(Request body,String ip);
    Result confirm(Confirm body,String ip);
}
