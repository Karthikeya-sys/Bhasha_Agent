
package BhashaSahay.repository;

import BhashaSahay.entity.GovernmentService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GovernmentServiceRepository
        extends JpaRepository<GovernmentService, Long> {

    List<GovernmentService> findByActiveTrue();

    List<GovernmentService> findByNameContainingIgnoreCaseAndActiveTrue(String name);

    List<GovernmentService> findByCategoryIgnoreCaseAndActiveTrue(String category);

    List<GovernmentService> findByAuthorityIgnoreCaseAndActiveTrue(String authority);

    List<GovernmentService> findByVerificationStatusIgnoreCaseAndActiveTrue(
            String verificationStatus
    );

    @Query("""
        SELECT g FROM GovernmentService g
        WHERE g.active = true
        AND (
            LOWER(g.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(g.category, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(g.department, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(g.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(COALESCE(g.searchKeywords, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
        )
        ORDER BY g.name ASC
    """)
    List<GovernmentService> searchActiveServices(
            @Param("keyword") String keyword
    );
}
