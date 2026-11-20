package gigverse.bl.domain;

import java.util.Objects;

public class Skill {

    private final Long skillId;
    private final String name;

    public Skill(Long skillId, String name) {
        this.skillId = skillId;
        this.name = name;
    }

    public Long getSkillId() {
        return skillId;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Skill skill = (Skill) o;
        return Objects.equals(skillId, skill.skillId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(skillId);
    }

    @Override
    public String toString() {
        return name;
    }
}
