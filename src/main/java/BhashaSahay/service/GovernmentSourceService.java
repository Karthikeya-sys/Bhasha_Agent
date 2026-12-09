
package BhashaSahay.service;

import BhashaSahay.dto.GovernmentSourceRequest;
import BhashaSahay.dto.GovernmentSourceResponse;
import BhashaSahay.entity.GovernmentSource;
import BhashaSahay.repository.GovernmentSourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class GovernmentSourceService {

    private final GovernmentSourceRepository repository;

    public GovernmentSourceService(GovernmentSourceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public GovernmentSourceResponse create(GovernmentSourceRequest request) {

        validateOfficialUrl(request.getBaseUrl());

        if (repository.existsByBaseUrlIgnoreCase(request.getBaseUrl())) {
            throw new IllegalArgumentException(
                    "A government source with this URL already exists"
            );
        }

        GovernmentSource source = new GovernmentSource();
        mapRequest(source, request);

        return mapResponse(repository.save(source));
    }

    @Transactional(readOnly = true)
    public List<GovernmentSourceResponse> getAll() {
        return repository.findByActiveTrue()
                .stream()
                .map(this::mapResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GovernmentSourceResponse getById(Long id) {
        return mapResponse(findSource(id));
    }

    @Transactional(readOnly = true)
    public List<GovernmentSourceResponse> search(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return getAll();
        }

        String search = keyword.toLowerCase(Locale.ROOT);

        return repository.findByActiveTrue()
                .stream()
                .filter(source ->
                        contains(source.getSourceName(), search)
                                || contains(source.getDepartment(), search)
                                || contains(source.getJurisdiction(), search)
                                || contains(source.getSourceType(), search)
                                || contains(source.getDescription(), search)
                )
                .map(this::mapResponse)
                .toList();
    }

    @Transactional
    public GovernmentSourceResponse update(
            Long id,
            GovernmentSourceRequest request
    ) {

        validateOfficialUrl(request.getBaseUrl());

        GovernmentSource source = findSource(id);

        repository.findByBaseUrlIgnoreCase(request.getBaseUrl())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Another source already uses this URL"
                    );
                });

        mapRequest(source, request);

        return mapResponse(repository.save(source));
    }

    @Transactional
    public GovernmentSourceResponse updateCheckDate(Long id) {

        GovernmentSource source = findSource(id);
        source.setLastCheckedAt(LocalDateTime.now());

        return mapResponse(repository.save(source));
    }

    @Transactional
    public void deactivate(Long id) {

        GovernmentSource source = findSource(id);
        source.setActive(false);

        repository.save(source);
    }

    private GovernmentSource findSource(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Government source not found with ID: " + id
                        )
                );
    }

    private void mapRequest(
            GovernmentSource source,
            GovernmentSourceRequest request
    ) {
        source.setSourceName(request.getSourceName().trim());
        source.setSourceType(request.getSourceType());
        source.setJurisdiction(request.getJurisdiction());
        source.setDepartment(request.getDepartment());
        source.setBaseUrl(request.getBaseUrl().trim());
        source.setDescription(request.getDescription());
        source.setAccessMethod(
                request.getAccessMethod() == null
                        ? "MANUAL" : request.getAccessMethod()
        );
        source.setVerificationStatus(
                request.getVerificationStatus() == null
                        ? "NEEDS_REVIEW" : request.getVerificationStatus()
        );
    }

    private GovernmentSourceResponse mapResponse(
            GovernmentSource source
    ) {
        GovernmentSourceResponse response =
                new GovernmentSourceResponse();

        response.setId(source.getId());
        response.setSourceName(source.getSourceName());
        response.setSourceType(source.getSourceType());
        response.setJurisdiction(source.getJurisdiction());
        response.setDepartment(source.getDepartment());
        response.setBaseUrl(source.getBaseUrl());
        response.setDescription(source.getDescription());
        response.setAccessMethod(source.getAccessMethod());
        response.setVerificationStatus(source.getVerificationStatus());
        response.setLastCheckedAt(source.getLastCheckedAt());
        response.setActive(source.getActive());
        response.setCreatedAt(source.getCreatedAt());
        response.setUpdatedAt(source.getUpdatedAt());

        return response;
    }

    private boolean contains(String value, String search) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(search);
    }

    private void validateOfficialUrl(String url) {
        if (url == null
                || !(url.startsWith("https://")
                || url.startsWith("http://"))) {
            throw new IllegalArgumentException(
                    "A valid HTTP or HTTPS source URL is required"
            );
        }
    }
}
