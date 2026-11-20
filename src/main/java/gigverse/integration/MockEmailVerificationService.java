package gigverse.integration;

import gigverse.bl.spi.EmailVerificationService;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MockEmailVerificationService implements EmailVerificationService {

    private final Map<String, String> codes = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    @Override
    public void sendVerificationCode(String email) {
        if (email == null) {
            return;
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.put(normalize(email), code);
    }

    @Override
    public boolean verifyCode(String email, String code) {
        if (email == null || code == null) {
            return false;
        }
        String expected = codes.get(normalize(email));
        return expected != null && expected.equals(code.trim());
    }

    public String getLastCode(String email) {
        if (email == null) {
            return null;
        }
        return codes.get(normalize(email));
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
