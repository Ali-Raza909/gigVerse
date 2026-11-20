package gigverse.bl.spi;

public interface EmailVerificationService {

    void sendVerificationCode(String email);

    boolean verifyCode(String email, String code);
}
