package gigverse.bl.controller;

import gigverse.bl.domain.Contract;
import gigverse.bl.domain.Review;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.repository.ContractRepository;
import gigverse.bl.repository.ReviewRepository;
import gigverse.bl.repository.UnitOfWork;
import gigverse.bl.security.SessionContext;
import gigverse.bl.validation.Validator;

import java.time.Clock;
import java.util.UUID;

public class ReviewController extends BaseController {

    private final ContractRepository contracts;
    private final ReviewRepository reviews;
    private final Clock clock;
    private final UnitOfWork uow;

    public ReviewController(SessionContext session,
                            ContractRepository contracts,
                            ReviewRepository reviews,
                            Clock clock,
                            UnitOfWork uow) {
        super(session);
        this.contracts = contracts;
        this.reviews = reviews;
        this.clock = clock;
        this.uow = uow;
    }

    public void submitReview(Long contractId, int rating, String comment) {
        UUID userId = requireCurrentUser();
        Validator.of()
                .range("rating", rating, 1, 5)
                .maxLength("comment", comment, 500)
                .throwIfInvalid();
        if (contractId == null) {
            throw new NotFoundException("Contract not found.");
        }
        uow.transactional(() -> {
            Contract contract = contracts.findById(contractId)
                    .orElseThrow(() -> new NotFoundException("Contract not found."));
            Review review = contract.createReview(userId, rating, comment, clock);
            reviews.save(review);
            contracts.save(contract);
        });
    }
}
