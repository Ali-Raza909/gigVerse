package gigverse.bl.repository;

import gigverse.bl.domain.Contract;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContractRepository {

    Optional<Contract> findById(Long contractId);

    Optional<Contract> findByBid(Long bidId);

    Optional<Contract> findByMilestone(Long milestoneId);

    List<Contract> findForUser(UUID userId);

    record Parties(String client, String freelancer) {}

    Optional<Parties> findParties(Long contractId, UUID participant);

    void save(Contract contract);
}
