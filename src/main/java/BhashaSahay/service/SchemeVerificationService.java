
package BhashaSahay.service;

import BhashaSahay.dto.SchemeVerificationRequest;
import BhashaSahay.dto.SchemeVerificationResponse;
import BhashaSahay.entity.SchemeVerification;
import BhashaSahay.repository.SchemeRepository;
import BhashaSahay.repository.SchemeVerificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SchemeVerificationService {

    private final SchemeVerificationRepository verificationRepository;
    private final SchemeRepository schemeRepository;

    public SchemeVerificationService(
            SchemeVerificationRepository verificationRepository,
            SchemeRepository schemeRepository) {
        this.verificationRepository = verificationRepository;
        this.schemeRepository = schemeRepository;
    }

    @Transactional
    public SchemeVerificationResponse save(
            Long schemeId,
            SchemeVerificationRequest request) {

        if (!schemeRepository.existsById(schemeId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Scheme not found");
        }

        String status = request.getVerificationStatus()
                .trim().toUpperCase();

        SchemeVerification verification =
                verificationRepository.findBySchemeId(schemeId)
                        .orElseGet(SchemeVerification::new);

        verification.setSchemeId(schemeId);
        verification.setVerificationStatus(status);
        verification.setSourceUrl(request.getSourceUrl());
        verification.setSourceName(request.getSourceName());
        verification.setApplicationUrl(request.getApplicationUrl());
        verification.setVerificationNotes(request.getVerificationNotes());
        verification.setLastVerifiedAt(request.getLastVerifiedAt());

        if ("VERIFIED".equals(status)
                && (request.getSourceUrl() == null
                || request.getSourceUrl().isBlank()
                || request.getLastVerifiedAt() == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A verified scheme must have a source URL and verification date");
        }

        return toResponse(verificationRepository.save(verification));
    }

    @Transactional(readOnly = true)
    public SchemeVerificationResponse getBySchemeId(Long schemeId) {
        return verificationRepository.findBySchemeId(schemeId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Verification record not found for this scheme"));
    }

    @Transactional(readOnly = true)
    public List<SchemeVerificationResponse> getByStatus(String status) {
        return verificationRepository
                .findByVerificationStatusIgnoreCase(status.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private SchemeVerificationResponse toResponse(
            SchemeVerification verification) {

        SchemeVerificationResponse response =
                new SchemeVerificationResponse();

        response.setId(verification.getId());
        response.setSchemeId(verification.getSchemeId());
        response.setVerificationStatus(
                verification.getVerificationStatus());
        response.setSourceUrl(verification.getSourceUrl());
        response.setSourceName(verification.getSourceName());
        response.setApplicationUrl(verification.getApplicationUrl());
        response.setVerificationNotes(
                verification.getVerificationNotes());
        response.setLastVerifiedAt(verification.getLastVerifiedAt());
        response.setUpdatedAt(verification.getUpdatedAt());

        return response;
    }
}
