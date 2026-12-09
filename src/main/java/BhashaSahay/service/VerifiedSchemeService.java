
package BhashaSahay.service;

import BhashaSahay.entity.Scheme;
import BhashaSahay.entity.SchemeVerification;
import BhashaSahay.repository.SchemeRepository;
import BhashaSahay.repository.SchemeVerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class VerifiedSchemeService {

    private final SchemeRepository schemeRepository;
    private final SchemeVerificationRepository verificationRepository;

    public VerifiedSchemeService(
            SchemeRepository schemeRepository,
            SchemeVerificationRepository verificationRepository) {
        this.schemeRepository = schemeRepository;
        this.verificationRepository = verificationRepository;
    }

    @Transactional(readOnly = true)
    public List<Scheme> getVerifiedActiveSchemes() {

        Set<Long> verifiedSchemeIds = verificationRepository
                .findByVerificationStatusIgnoreCase("VERIFIED")
                .stream()
                .map(SchemeVerification::getSchemeId)
                .collect(Collectors.toSet());

        if (verifiedSchemeIds.isEmpty()) {
            return List.of();
        }

        return schemeRepository.findByActiveTrue()
                .stream()
                .filter(scheme -> verifiedSchemeIds.contains(scheme.getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Scheme> searchVerifiedActiveSchemes(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return getVerifiedActiveSchemes();
        }

        String normalizedKeyword = keyword.trim().toLowerCase();

        return getVerifiedActiveSchemes()
                .stream()
                .filter(scheme ->
                        scheme.getName() != null
                                && scheme.getName().toLowerCase()
                                .contains(normalizedKeyword)
                                || scheme.getCategory() != null
                                && scheme.getCategory().toLowerCase()
                                .contains(normalizedKeyword)
                                || scheme.getDescription() != null
                                && scheme.getDescription().toLowerCase()
                                .contains(normalizedKeyword))
                .toList();
    }
}
