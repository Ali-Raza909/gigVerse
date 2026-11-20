package gigverse.bl.repository;

import gigverse.bl.domain.University;

import java.util.Optional;

public interface UniversityRepository {

    Optional<University> findById(String universityId);

    Optional<University> findByEmailDomain(String emailDomain);
}
