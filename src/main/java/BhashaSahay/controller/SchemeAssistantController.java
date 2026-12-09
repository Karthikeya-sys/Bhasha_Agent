
package BhashaSahay.controller;

import BhashaSahay.dto.AssistantQuestionRequest;
import BhashaSahay.dto.SchemeAssistantResponse;
import BhashaSahay.service.SchemeAssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
@CrossOrigin(origins = "http://localhost:5173")
public class SchemeAssistantController {

    private final SchemeAssistantService schemeAssistantService;

    public SchemeAssistantController(
            SchemeAssistantService schemeAssistantService) {

        this.schemeAssistantService = schemeAssistantService;
    }

    @PostMapping("/ask")
    public SchemeAssistantResponse askQuestion(
            @Valid @RequestBody AssistantQuestionRequest request) {

        return schemeAssistantService.askQuestion(
                request.getQuestion()
        );
    }
}
