package gigverse.bl.controller;

import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.PayoutAccount;
import gigverse.bl.domain.PortfolioItem;
import gigverse.bl.domain.Skill;
import gigverse.bl.domain.Student;
import gigverse.bl.dto.PortfolioItemData;
import gigverse.bl.exception.BusinessRuleException;
import gigverse.bl.exception.NotFoundException;
import gigverse.bl.exception.ValidationException;
import gigverse.bl.repository.StudentRepository;
import gigverse.bl.security.SessionContext;
import gigverse.bl.validation.Validator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ProfileController extends BaseController {

    private final StudentRepository students;
    private final Clock clock;

    public ProfileController(SessionContext session, StudentRepository students, Clock clock) {
        super(session);
        this.students = students;
        this.clock = clock;
    }

    public String displayName() {
        return students.findById(requireCurrentUser()).map(Student::getName)
                .orElseThrow(() -> new NotFoundException("Student not found."));
    }

    public FreelancerProfile openPortfolio() {
        return requireFreelancerProfile();
    }

    public void startAddItem() {
        requireFreelancerProfile();
    }

    public void saveItem(PortfolioItemData data) {
        UUID userId = requireCurrentUser();
        validateItemData(data);

        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile profile = requireFreelancerProfile(student);
        Set<Skill> skills = resolveSkills(data.skillIds());

        if (data.itemId() == null) {
            profile.addPortfolioItem(null, data.title(), data.description(), data.category(),
                    data.linkOrFile(), data.completionDate(), skills);
        } else {
            profile.updatePortfolioItem(data.itemId(), data.title(), data.description(), data.category(),
                    data.linkOrFile(), data.completionDate(), skills);
        }
        students.save(student);
    }

    public void deleteItem(Long itemId) {
        UUID userId = requireCurrentUser();
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile profile = requireFreelancerProfile(student);
        profile.removePortfolioItem(itemId);
        students.save(student);
    }

    public void addSkill(Long skillId) {
        UUID userId = requireCurrentUser();
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile profile = requireFreelancerProfile(student);
        Skill skill = resolveSkill(skillId);
        profile.addSkill(skill);
        students.save(student);
    }

    public void removeSkill(Long skillId) {
        UUID userId = requireCurrentUser();
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile profile = requireFreelancerProfile(student);
        Skill skill = resolveSkill(skillId);
        profile.removeSkill(skill);
        students.save(student);
    }

    public void setPayoutAccount(String accountRef, String accountTitle, String provider) {
        UUID userId = requireCurrentUser();
        Validator.of()
                .required("Account number or IBAN", accountRef)
                .maxLength("Account number or IBAN", accountRef, 60)
                .required("Account holder’s name", accountTitle)
                .maxLength("Account holder’s name", accountTitle, 100)
                .required("Bank or wallet provider", provider)
                .maxLength("Bank or wallet provider", provider, 40)
                .throwIfInvalid();

        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        FreelancerProfile profile = requireFreelancerProfile(student);
        profile.setPayoutAccount(PayoutAccount.restore(accountRef, accountTitle, provider));
        students.save(student);
    }

    public List<Skill> availableSkills() {
        requireCurrentUser();
        return students.findAllSkills();
    }

    public FreelancerProfile getPortfolio() {
        return requireFreelancerProfile();
    }

    private FreelancerProfile requireFreelancerProfile() {
        UUID userId = requireCurrentUser();
        Student student = students.findById(userId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        return requireFreelancerProfile(student);
    }

    private FreelancerProfile requireFreelancerProfile(Student student) {
        FreelancerProfile profile = student.getFreelancerProfile();
        if (profile == null) {
            throw new BusinessRuleException("Freelancer profile not found.");
        }
        return profile;
    }

    private void validateItemData(PortfolioItemData data) {
        if (data == null) {
            throw new ValidationException("portfolioItem", "Portfolio item data is required.");
        }
        Validator.of()
                .required("title", data.title())
                .maxLength("title", data.title(), 100)
                .required("category", data.category())
                .maxLength("category", data.category(), 60)
                .required("linkOrFile", data.linkOrFile())
                .maxLength("linkOrFile", data.linkOrFile(), 500)
                .required("description", data.description())
                .maxLength("description", data.description(), 1000)
                .throwIfInvalid();
        if (data.completionDate() == null) {
            throw new ValidationException("completionDate", "Completion date is required.");
        }
        if (data.completionDate().isAfter(LocalDate.now(clock))) {
            throw new ValidationException("completionDate", "Completion date cannot be in the future.");
        }
    }

    private Set<Skill> resolveSkills(Set<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> wanted = new LinkedHashSet<>(skillIds);
        Set<Skill> resolved = new LinkedHashSet<>();
        for (Skill skill : students.findAllSkills()) {
            if (skill != null && wanted.contains(skill.getSkillId())) {
                resolved.add(skill);
            }
        }
        return resolved;
    }

    private Skill resolveSkill(Long skillId) {
        if (skillId == null) {
            throw new NotFoundException("Skill not found.");
        }
        for (Skill skill : students.findAllSkills()) {
            if (skill != null && skillId.equals(skill.getSkillId())) {
                return skill;
            }
        }
        throw new NotFoundException("Skill not found.");
    }
}
