package vn.foffice.backend.auth.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import vn.foffice.backend.auth.ICredentialSender;

@Component
@Conditional(SmtpCredentialSender.HostConfigured.class)
public class SmtpCredentialSender implements ICredentialSender {
    static class HostConfigured implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return StringUtils.hasText(context.getEnvironment().getProperty("spring.mail.host"));
        }
    }

    private final JavaMailSender mail;
    private final String from;

    public SmtpCredentialSender(JavaMailSender mail, @Value("${access.from}") String from) {
        if (!StringUtils.hasText(from)) {
            throw new IllegalArgumentException("Set SMTP_FROM or SMTP_USERNAME when SMTP is configured.");
        }
        this.mail = mail;
        this.from = from;
    }

    public void send(String email, String kind, String value) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        boolean otp = kind.equals("OTP");
        message.setSubject(otp ? "Mã xác minh FOffice" : "Mật khẩu tạm FOffice");
        message.setText((otp ? "Mã xác minh của bạn là " : "Hãy đăng nhập và đổi mật khẩu tạm sau đây ngay khi nhận được.\n") + value);
        mail.send(message);
    }
}
