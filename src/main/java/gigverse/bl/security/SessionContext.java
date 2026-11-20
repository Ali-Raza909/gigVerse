package gigverse.bl.security;

import gigverse.bl.exception.AuthenticationException;
import gigverse.bl.spi.TokenService;

import java.util.UUID;

public final class SessionContext {

    private final TokenService tokens;
    private volatile String token;

    public SessionContext(TokenService tokens) {
        this.tokens = tokens;
    }

    public void start(String jwt) {
        this.token = jwt;
    }

    public void end() {
        this.token = null;
    }

    public UUID currentUserId() {
        if (token == null) {
            throw new AuthenticationException("Please log in.");
        }
        return tokens.validateToken(token);
    }
}
