
package BhashaSahay.controller;

import BhashaSahay.dto.EligibilityCheckRequest;
import BhashaSahay.dto.EligibilityResult;
import BhashaSahay.service.EligibilityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/eligibility")
@CrossOrigin(origins = "http://localhost:5173")
public class EligibilityController {

    private final EligibilityService eligibilityService;

    public EligibilityController(EligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    @PostMapping("/check")
    public List<EligibilityResult> checkEligibility(
            @Valid @RequestBody EligibilityCheckRequest request) {

        return eligibilityService.checkEligibility(request);
    }
}
