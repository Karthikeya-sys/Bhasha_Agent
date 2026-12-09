
package BhashaSahay.controller;

import BhashaSahay.dto.AssistantQuestionRequest;
import BhashaSahay.dto.ContextAnalysisResponse;
import BhashaSahay.service.ContextExtractionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
@CrossOrigin(origins = "http://localhost:5173")
public class ContextAnalysisController {

    private final ContextExtractionService contextExtractionService;

    public ContextAnalysisController(
            ContextExtractionService contextExtractionService) {

        this.contextExtractionService = contextExtractionService;
    }

    @PostMapping("/analyze")
    public ContextAnalysisResponse analyzeQuestion(
            @Valid @RequestBody AssistantQuestionRequest request) {

        return contextExtractionService.analyzeQuestion(
                request.getQuestion()
        );
    }
}
