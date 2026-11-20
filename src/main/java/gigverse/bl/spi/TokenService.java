package gigverse.bl.spi;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface TokenService {

    String issueToken(UUID userId, List<String> roles, LocalDate validUntil);

    UUID validateToken(String token);
}
