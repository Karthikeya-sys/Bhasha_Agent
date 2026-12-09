
package BhashaSahay.repository;

import BhashaSahay.entity.Scheme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SchemeRepository extends JpaRepository<Scheme, Long> {

    // Search schemes by name (case-insensitive)
    List<Scheme> findByNameContainingIgnoreCase(String keyword);

    // Filter schemes by category
    List<Scheme> findByCategoryIgnoreCase(String category);

    // Filter schemes by government authority
    List<Scheme> findByAuthorityIgnoreCase(String authority);

    // Retrieve only active schemes
    List<Scheme> findByActiveTrue();

    // Search active schemes by name
    List<Scheme> findByNameContainingIgnoreCaseAndActiveTrue(String keyword);

    // Filter active schemes by category
    List<Scheme> findByCategoryIgnoreCaseAndActiveTrue(String category);

    // Filter active schemes by authority
    List<Scheme> findByAuthorityIgnoreCaseAndActiveTrue(String authority);
}
