package gigverse.bl.domain;

import gigverse.bl.dto.GigData;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public class ClientProfile extends Profile {

    private final UUID userId;
    private final String universityId;
    private int cancellationCount;

    public ClientProfile(UUID userId, String universityId) {
        super();
        this.userId = userId;
        this.universityId = universityId;
        this.cancellationCount = 0;
    }

    ClientProfile(UUID userId, String universityId, double averageRating, int ratingCount, int cancellationCount) {
        super(averageRating, ratingCount);
        this.userId = userId;
        this.universityId = universityId;
        this.cancellationCount = cancellationCount;
    }

    public static ClientProfile restore(UUID userId, String universityId, double averageRating, int ratingCount, int cancellationCount) {
        return new ClientProfile(userId, universityId, averageRating, ratingCount, cancellationCount);
    }

    public Gig postGig(GigData data, Set<Skill> requiredSkills, Clock clock, int expiryDays) {
        LocalDateTime posted = LocalDateTime.now(clock);
        LocalDateTime expiry = posted.plusDays(expiryDays);
        return new Gig(
                null,
                this,
                universityId,
                data.title(),
                data.description(),
                data.category(),
                data.budgetMin(),
                data.budgetMax(),
                data.deadline(),
                posted,
                expiry,
                GigStatus.OPEN,
                requiredSkills
        );
    }

    public void recordCancellation() {
        cancellationCount++;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getUniversityId() {
        return universityId;
    }

    public int getCancellationCount() {
        return cancellationCount;
    }

    @Override
    public String roleName() {
        return "Client";
    }
}
