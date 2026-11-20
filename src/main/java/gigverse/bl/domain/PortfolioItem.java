package gigverse.bl.domain;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class PortfolioItem {

    private Long itemId;
    private String title;
    private String description;
    private String category;
    private String linkOrFile;
    private LocalDate completionDate;
    private final Set<Skill> skills = new LinkedHashSet<>();

    PortfolioItem(Long itemId, String title, String description, String category,
                  String linkOrFile, LocalDate completionDate, Set<Skill> skills) {
        this.itemId = itemId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.linkOrFile = linkOrFile;
        this.completionDate = completionDate;
        if (skills != null) {
            this.skills.addAll(skills);
        }
    }

    public static PortfolioItem restore(Long itemId, String title, String description, String category,
                                        String linkOrFile, LocalDate completionDate, Set<Skill> skills) {
        return new PortfolioItem(itemId, title, description, category, linkOrFile, completionDate, skills);
    }

    public void assignId(Long itemId) {
        if (this.itemId == null) {
            this.itemId = itemId;
        }
    }

    void update(String title, String description, String category, String linkOrFile,
                LocalDate completionDate, Set<Skill> skills) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.linkOrFile = linkOrFile;
        this.completionDate = completionDate;
        this.skills.clear();
        if (skills != null) {
            this.skills.addAll(skills);
        }
    }

    public Long getItemId() {
        return itemId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public String getLinkOrFile() {
        return linkOrFile;
    }

    public LocalDate getCompletionDate() {
        return completionDate;
    }

    public Set<Skill> getSkills() {
        return Collections.unmodifiableSet(skills);
    }
}
