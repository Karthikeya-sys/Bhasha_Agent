
package BhashaSahay.controller;

import BhashaSahay.dto.AssistantQuestionRequest;
import BhashaSahay.dto.ContextAwareAssistantResponse;
import BhashaSahay.service.ContextAwareAssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
@CrossOrigin(origins = "http://localhost:5173")
public class ContextAwareAssistantController {

    private final ContextAwareAssistantService assistantService;

    public ContextAwareAssistantController(
            ContextAwareAssistantService assistantService) {

        this.assistantService = assistantService;
    }

    @PostMapping("/chat")
    public ContextAwareAssistantResponse chat(
            @Valid @RequestBody AssistantQuestionRequest request) {

        return assistantService.processQuestion(
                request.getQuestion()
        );
    }
}
