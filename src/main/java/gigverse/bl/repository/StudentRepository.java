package gigverse.bl.repository;

import gigverse.bl.domain.ClientProfile;
import gigverse.bl.domain.FreelancerProfile;
import gigverse.bl.domain.Skill;
import gigverse.bl.domain.Student;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRepository {

    Optional<Student> findById(UUID userId);

    Optional<Student> findByEmailOrId(String emailOrId);

    boolean existsByEmailOrId(String emailOrId);

    Optional<ClientProfile> findClientProfile(UUID userId);

    Optional<FreelancerProfile> findFreelancerProfile(UUID userId);

    void save(Student student);

    List<Skill> findAllSkills();
}
