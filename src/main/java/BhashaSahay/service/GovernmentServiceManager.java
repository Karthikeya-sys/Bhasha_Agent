
package BhashaSahay.service;

import BhashaSahay.dto.GovernmentServiceRequest;
import BhashaSahay.dto.GovernmentServiceResponse;
import BhashaSahay.entity.GovernmentService;
import BhashaSahay.exception.ResourceNotFoundException;
import BhashaSahay.repository.GovernmentServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class GovernmentServiceManager {

    private final GovernmentServiceRepository repository;

    public GovernmentServiceManager(GovernmentServiceRepository repository) {
        this.repository = repository;
    }

    public GovernmentServiceResponse create(GovernmentServiceRequest request) {
        validateVerification(request);

        GovernmentService service = new GovernmentService();
        copyRequestToEntity(request, service);

        if (request.getVerificationStatus() == null
                || request.getVerificationStatus().isBlank()) {
            service.setVerificationStatus("NEEDS_REVIEW");
        }

        service.setActive(true);

        return toResponse(repository.save(service));
    }

    @Transactional(readOnly = true)
    public List<GovernmentServiceResponse> getAll() {
        return repository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public GovernmentServiceResponse getById(Long id) {
        GovernmentService service = repository.findById(id)
                .filter(GovernmentService::isActive)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Government service not found with id: " + id
                        ));

        return toResponse(service);
    }

    @Transactional(readOnly = true)
    public List<GovernmentServiceResponse> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }

        return repository.searchActiveServices(keyword.trim())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<GovernmentServiceResponse> getByCategory(String category) {
        return repository.findByCategoryIgnoreCaseAndActiveTrue(category)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<GovernmentServiceResponse> getByAuthority(String authority) {
        return repository.findByAuthorityIgnoreCaseAndActiveTrue(
                        authority.toUpperCase(Locale.ROOT)
                )
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public GovernmentServiceResponse update(
            Long id,
            GovernmentServiceRequest request
    ) {
        GovernmentService service = repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Government service not found with id: " + id
                        ));

        validateVerification(request);
        copyRequestToEntity(request, service);

        return toResponse(repository.save(service));
    }

    public void deactivate(Long id) {
        GovernmentService service = repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Government service not found with id: " + id
                        ));

        service.setActive(false);
        repository.save(service);
    }

    private void validateVerification(GovernmentServiceRequest request) {
        String status = request.getVerificationStatus();

        if (status == null || status.isBlank()) {
            return;
        }

        status = status.trim().toUpperCase(Locale.ROOT);

        if (!List.of(
                "VERIFIED",
                "NEEDS_REVIEW",
                "OUTDATED",
                "DISCONTINUED"
        ).contains(status)) {
            throw new IllegalArgumentException(
                    "Invalid verification status."
            );
        }

        if ("VERIFIED".equals(status)) {
            if (request.getSourceUrl() == null
                    || request.getSourceUrl().isBlank()
                    || request.getLastVerifiedAt() == null) {
                throw new IllegalArgumentException(
                        "A source URL and last verified date are required "
                                + "before marking a service as VERIFIED."
                );
            }
        }
    }

    private void copyRequestToEntity(
            GovernmentServiceRequest request,
            GovernmentService service
    ) {
        service.setName(request.getName().trim());
        service.setCategory(request.getCategory().trim());

        service.setAuthority(
                request.getAuthority() == null
                        ? null
                        : request.getAuthority().trim().toUpperCase(Locale.ROOT)
        );

        service.setDepartment(request.getDepartment());
        service.setDescription(request.getDescription());
        service.setEligibility(request.getEligibility());
        service.setRequiredDocuments(request.getRequiredDocuments());
        service.setApplicationProcess(request.getApplicationProcess());
        service.setOfficialWebsite(request.getOfficialWebsite());
        service.setSourceUrl(request.getSourceUrl());
        service.setLastVerifiedAt(request.getLastVerifiedAt());
        service.setSearchKeywords(request.getSearchKeywords());

        if (request.getVerificationStatus() != null
                && !request.getVerificationStatus().isBlank()) {
            service.setVerificationStatus(
                    request.getVerificationStatus()
                            .trim()
                            .toUpperCase(Locale.ROOT)
            );
        } else if (service.getVerificationStatus() == null) {
            service.setVerificationStatus("NEEDS_REVIEW");
        }
    }

    private GovernmentServiceResponse toResponse(
            GovernmentService service
    ) {
        GovernmentServiceResponse response =
                new GovernmentServiceResponse();

        response.setId(service.getId());
        response.setName(service.getName());
        response.setCategory(service.getCategory());
        response.setAuthority(service.getAuthority());
        response.setDepartment(service.getDepartment());
        response.setDescription(service.getDescription());
        response.setEligibility(service.getEligibility());
        response.setRequiredDocuments(service.getRequiredDocuments());
        response.setApplicationProcess(service.getApplicationProcess());
        response.setOfficialWebsite(service.getOfficialWebsite());
        response.setSourceUrl(service.getSourceUrl());
        response.setLastVerifiedAt(service.getLastVerifiedAt());
        response.setVerificationStatus(service.getVerificationStatus());
        response.setSearchKeywords(service.getSearchKeywords());
        response.setActive(service.isActive());
        response.setCreatedAt(service.getCreatedAt());
        response.setUpdatedAt(service.getUpdatedAt());

        return response;
    }
}
