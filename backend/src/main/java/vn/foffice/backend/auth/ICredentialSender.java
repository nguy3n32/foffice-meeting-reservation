package vn.foffice.backend.auth;

public interface ICredentialSender {
    void send(String email, String kind, String value);
}
