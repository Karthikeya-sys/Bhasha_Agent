
package BhashaSahay.repository;

import BhashaSahay.entity.SchemeVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SchemeVerificationRepository
        extends JpaRepository<SchemeVerification, Long> {

    Optional<SchemeVerification> findBySchemeId(Long schemeId);

    boolean existsBySchemeId(Long schemeId);

    List<SchemeVerification> findByVerificationStatusIgnoreCase(
            String verificationStatus
    );
}
