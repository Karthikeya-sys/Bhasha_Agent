
package BhashaSahay.controller;

import BhashaSahay.dto.SchemeVerificationRequest;
import BhashaSahay.dto.SchemeVerificationResponse;
import BhashaSahay.service.SchemeVerificationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scheme-verification")
public class SchemeVerificationController {

    private final SchemeVerificationService verificationService;

    public SchemeVerificationController(
            SchemeVerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping("/{schemeId}")
    public SchemeVerificationResponse getBySchemeId(
            @PathVariable Long schemeId) {
        return verificationService.getBySchemeId(schemeId);
    }

    @GetMapping("/status/{status}")
    public List<SchemeVerificationResponse> getByStatus(
            @PathVariable String status) {
        return verificationService.getByStatus(status);
    }

    @PostMapping("/{schemeId}")
    public SchemeVerificationResponse saveVerification(
            @PathVariable Long schemeId,
            @Valid @RequestBody SchemeVerificationRequest request) {
        return verificationService.save(schemeId, request);
    }
}
