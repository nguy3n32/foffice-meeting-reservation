package vn.foffice.backend.access;

import org.springframework.stereotype.Service;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import static java.nio.charset.StandardCharsets.UTF_8;

@Service
public class SecretService {
    private final SecureRandom random = new SecureRandom();
    private final byte[] key;

    public SecretService(AccessProperties properties) {
        key = Base64.getDecoder().decode(properties.key());
    }

    public String mac(String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key,"HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(text.getBytes(UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public String randomToken(int bytes) {
        byte[] value = new byte[bytes];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    public String digits(int length) {
        var code = new StringBuilder();
        while (code.length() < length) code.append(random.nextInt(10));
        return code.toString();
    }

    public String seal(UUID id, String value) {
        String nonce = randomToken(12);
        return nonce + "." + Base64.getEncoder().encodeToString(
                crypt(id, Cipher.ENCRYPT_MODE, nonce, value.getBytes(UTF_8)));
    }

    public String open(UUID id, String value) {
        int sep = value.indexOf('.');
        return new String(crypt(id, Cipher.DECRYPT_MODE, value.substring(0,sep),
                Base64.getDecoder().decode(value.substring(sep+1))), UTF_8);
    }

    private byte[] crypt(UUID id, int mode, String nonce, byte[] data) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            var aes = new SecretKeySpec(Base64.getDecoder().decode(mac("mail-key-v1")), "AES");
            cipher.init(mode, aes, new GCMParameterSpec(128, Base64.getUrlDecoder().decode(nonce)));
            cipher.updateAAD(id.toString().getBytes(UTF_8));
            return cipher.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
