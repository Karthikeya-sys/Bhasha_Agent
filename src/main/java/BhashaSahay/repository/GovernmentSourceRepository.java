
package BhashaSahay.repository;

import BhashaSahay.entity.GovernmentSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GovernmentSourceRepository
        extends JpaRepository<GovernmentSource, Long> {

    List<GovernmentSource> findByActiveTrue();

    List<GovernmentSource> findByJurisdictionIgnoreCaseAndActiveTrue(
            String jurisdiction
    );

    List<GovernmentSource> findBySourceTypeIgnoreCaseAndActiveTrue(
            String sourceType
    );

    List<GovernmentSource> findByVerificationStatusIgnoreCase(
            String verificationStatus
    );

    Optional<GovernmentSource> findByBaseUrlIgnoreCase(String baseUrl);

    boolean existsByBaseUrlIgnoreCase(String baseUrl);
}
