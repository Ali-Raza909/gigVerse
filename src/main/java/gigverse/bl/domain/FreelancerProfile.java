package gigverse.bl.domain;

import gigverse.bl.exception.NotFoundException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class FreelancerProfile extends Profile {

    private final UUID userId;
    private final Set<Skill> skills = new LinkedHashSet<>();
    private final List<PortfolioItem> portfolio = new ArrayList<>();
    private PayoutAccount payoutAccount;

    public FreelancerProfile(UUID userId) {
        super();
        this.userId = userId;
    }

    FreelancerProfile(UUID userId, double averageRating, int ratingCount,
                      Set<Skill> skills, List<PortfolioItem> portfolio, PayoutAccount payoutAccount) {
        super(averageRating, ratingCount);
        this.userId = userId;
        if (skills != null) {
            this.skills.addAll(skills);
        }
        if (portfolio != null) {
            this.portfolio.addAll(portfolio);
        }
        this.payoutAccount = payoutAccount;
    }

    public static FreelancerProfile restore(UUID userId, double averageRating, int ratingCount,
                                            Set<Skill> skills, List<PortfolioItem> portfolio,
                                            PayoutAccount payoutAccount) {
        return new FreelancerProfile(userId, averageRating, ratingCount, skills, portfolio, payoutAccount);
    }

    public PortfolioItem addPortfolioItem(Long itemId, String title, String description, String category,
                                          String linkOrFile, LocalDate completionDate, Set<Skill> itemSkills) {
        PortfolioItem item = new PortfolioItem(itemId, title, description, category, linkOrFile, completionDate, itemSkills);
        portfolio.add(item);
        return item;
    }

    public void updatePortfolioItem(Long itemId, String title, String description, String category,
                                    String linkOrFile, LocalDate completionDate, Set<Skill> itemSkills) {
        if (itemId == null) {
            throw new NotFoundException("Portfolio item not found.");
        }
        for (PortfolioItem item : portfolio) {
            if (itemId.equals(item.getItemId())) {
                item.update(title, description, category, linkOrFile, completionDate, itemSkills);
                return;
            }
        }
        throw new NotFoundException("Portfolio item not found.");
    }

    public void removePortfolioItem(Long itemId) {
        if (itemId == null) {
            throw new NotFoundException("Portfolio item not found.");
        }
        boolean removed = portfolio.removeIf(item -> itemId.equals(item.getItemId()));
        if (!removed) {
            throw new NotFoundException("Portfolio item not found.");
        }
    }

    public void addSkill(Skill skill) {
        if (skill != null) {
            skills.add(skill);
        }
    }

    public void removeSkill(Skill skill) {
        skills.remove(skill);
    }

    public boolean hasPayoutAccount() {
        return payoutAccount != null;
    }

    public void setPayoutAccount(PayoutAccount payoutAccount) {
        this.payoutAccount = payoutAccount;
    }

    public UUID getUserId() {
        return userId;
    }

    public Set<Skill> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public List<PortfolioItem> getPortfolio() {
        return Collections.unmodifiableList(portfolio);
    }

    public PayoutAccount getPayoutAccount() {
        return payoutAccount;
    }

    @Override
    public String roleName() {
        return "Freelancer";
    }
}
