package gigverse.bl.repository;

import gigverse.bl.domain.Gig;
import gigverse.bl.domain.GigSortOrder;
import gigverse.bl.domain.Skill;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface GigRepository {

    Optional<Gig> findById(Long gigId);

    List<Gig> findOpenMatching(String universityId, UUID excludeClient, Set<Skill> skills);

    List<Gig> search(String universityId,
                     UUID excludeClient,
                     Set<Skill> skills,
                     String keyword,
                     String category,
                     BigDecimal budgetMin,
                     BigDecimal budgetMax,
                     GigSortOrder sortOrder);

    List<Gig> findOpenExpired(Clock clock);

    List<Gig> findForClient(UUID userId);

    List<Gig> findForBidder(UUID userId);

    void save(Gig gig);
}
