package gigverse.integration;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import gigverse.bl.exception.AuthenticationException;
import gigverse.bl.spi.TokenService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class JwtTokenService implements TokenService {

    private final Algorithm algorithm;
    private final Clock clock;

    public JwtTokenService(String secret, Clock clock) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.clock = clock;
    }

    @Override
    public String issueToken(UUID userId, List<String> roles, LocalDate validUntil) {
        Instant now = clock.instant();
        Instant enrollmentEnd = validUntil.plusDays(1).atStartOfDay(clock.getZone()).toInstant();
        Instant sixtyMinutes = now.plus(Duration.ofMinutes(60));
        Instant expiresAt = sixtyMinutes.isBefore(enrollmentEnd) ? sixtyMinutes : enrollmentEnd;

        return JWT.create()
                .withSubject(userId.toString())
                .withClaim("roles", roles)
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(expiresAt))
                .sign(algorithm);
    }

    @Override
    public UUID validateToken(String token) {
        try {
            String subject = JWT.require(algorithm).build().verify(token).getSubject();
            return UUID.fromString(subject);
        } catch (JWTVerificationException | IllegalArgumentException e) {
            throw new AuthenticationException("Session expired. Please log in again.", e);
        }
    }
}
