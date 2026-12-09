
package BhashaSahay.service;

import BhashaSahay.dto.SchemeRequest;
import BhashaSahay.dto.SchemeResponse;
import BhashaSahay.entity.Scheme;
import BhashaSahay.exception.ResourceNotFoundException;
import BhashaSahay.repository.SchemeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SchemeService {

    private final SchemeRepository schemeRepository;

    public SchemeService(SchemeRepository schemeRepository) {
        this.schemeRepository = schemeRepository;
    }

    public SchemeResponse createScheme(SchemeRequest request) {
        Scheme scheme = new Scheme();
        updateSchemeFields(scheme, request);

        return convertToResponse(schemeRepository.save(scheme));
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> getAllSchemes() {
        return schemeRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> getActiveSchemes() {
        return schemeRepository.findByActiveTrue()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SchemeResponse getSchemeById(Long id) {
        return convertToResponse(findScheme(id));
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> searchSchemes(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be empty"
            );
        }

        return schemeRepository
                .findByNameContainingIgnoreCase(keyword.trim())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> getSchemesByCategory(String category) {
        return schemeRepository.findByCategoryIgnoreCase(category)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> getSchemesByAuthority(String authority) {
        validateAuthority(authority);

        return schemeRepository.findByAuthorityIgnoreCase(authority)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public SchemeResponse updateScheme(Long id, SchemeRequest request) {
        Scheme scheme = findScheme(id);
        updateSchemeFields(scheme, request);

        return convertToResponse(schemeRepository.save(scheme));
    }

    public void deleteScheme(Long id) {
        Scheme scheme = findScheme(id);
        schemeRepository.delete(scheme);
    }

    private Scheme findScheme(Long id) {
        return schemeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Government scheme not found with ID: " + id
                        )
                );
    }

    private void updateSchemeFields(
            Scheme scheme,
            SchemeRequest request) {

        validateAuthority(request.getAuthority());

        scheme.setName(request.getName().trim());
        scheme.setDescription(request.getDescription().trim());
        scheme.setCategory(request.getCategory().trim().toUpperCase());
        scheme.setAuthority(request.getAuthority().trim().toUpperCase());
        scheme.setBenefits(request.getBenefits());
        scheme.setEligibility(request.getEligibility());
        scheme.setRequiredDocuments(request.getRequiredDocuments());
        scheme.setApplicationProcess(request.getApplicationProcess());
        scheme.setOfficialWebsite(request.getOfficialWebsite());
        scheme.setApplicableState(request.getApplicableState());
        scheme.setDepartment(request.getDepartment());

        if (request.getActive() != null) {
            scheme.setActive(request.getActive());
        }
    }

    private void validateAuthority(String authority) {
        if (authority == null ||
                !(authority.trim().equalsIgnoreCase("CENTRAL") ||
                        authority.trim().equalsIgnoreCase("TELANGANA"))) {

            throw new IllegalArgumentException(
                    "Authority must be CENTRAL or TELANGANA"
            );
        }
    }

    private SchemeResponse convertToResponse(Scheme scheme) {
        SchemeResponse response = new SchemeResponse();

        response.setId(scheme.getId());
        response.setName(scheme.getName());
        response.setDescription(scheme.getDescription());
        response.setCategory(scheme.getCategory());
        response.setAuthority(scheme.getAuthority());
        response.setBenefits(scheme.getBenefits());
        response.setEligibility(scheme.getEligibility());
        response.setRequiredDocuments(scheme.getRequiredDocuments());
        response.setApplicationProcess(scheme.getApplicationProcess());
        response.setOfficialWebsite(scheme.getOfficialWebsite());
        response.setApplicableState(scheme.getApplicableState());
        response.setDepartment(scheme.getDepartment());
        response.setActive(scheme.isActive());
        response.setCreatedAt(scheme.getCreatedAt());
        response.setUpdatedAt(scheme.getUpdatedAt());

        return response;
    }
}
