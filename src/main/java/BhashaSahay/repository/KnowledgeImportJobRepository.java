
package BhashaSahay.repository;

import BhashaSahay.entity.KnowledgeImportJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgeImportJobRepository
        extends JpaRepository<KnowledgeImportJob, Long> {

    List<KnowledgeImportJob> findAllByOrderByFetchedAtDesc();

    List<KnowledgeImportJob> findBySourceIdOrderByFetchedAtDesc(
            Long sourceId
    );
}
