
package BhashaSahay.repository;

import BhashaSahay.entity.Scheme;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SchemeRepository extends JpaRepository<Scheme, Long> {

    // Load requiredDocuments together with the scheme.
    @Override
    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findAll();

    @Override
    @EntityGraph(attributePaths = "requiredDocuments")
    Optional<Scheme> findById(Long id);

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByNameContainingIgnoreCase(String keyword);

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByCategoryIgnoreCase(String category);

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByAuthorityIgnoreCase(String authority);

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByActiveTrue();

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByNameContainingIgnoreCaseAndActiveTrue(String keyword);

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByCategoryIgnoreCaseAndActiveTrue(String category);

    @EntityGraph(attributePaths = "requiredDocuments")
    List<Scheme> findByAuthorityIgnoreCaseAndActiveTrue(String authority);
}
