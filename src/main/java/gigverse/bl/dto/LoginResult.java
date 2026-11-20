package gigverse.bl.dto;

import java.util.UUID;

public record LoginResult(
        UUID userId,
        String name
) {
}
