
package BhashaSahay.repository;

import BhashaSahay.entity.ImportedKnowledgeRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImportedKnowledgeRecordRepository
        extends JpaRepository<ImportedKnowledgeRecord, Long> {

    Optional<ImportedKnowledgeRecord> findByFingerprint(
            String fingerprint
    );

    boolean existsByFingerprint(String fingerprint);

    List<ImportedKnowledgeRecord> findByImportJobId(Long importJobId);

    List<ImportedKnowledgeRecord> findByReviewStatusOrderByExtractedAtDesc(
            String reviewStatus
    );

    List<ImportedKnowledgeRecord> findAllByOrderByExtractedAtDesc();
}
