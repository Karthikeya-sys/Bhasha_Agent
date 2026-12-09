
package BhashaSahay.controller;

import BhashaSahay.dto.SchemeVerificationResponse;
import BhashaSahay.service.SchemeVerificationService;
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
}
