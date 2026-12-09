
package BhashaSahay.controller;

import BhashaSahay.service.GeminiService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final GeminiService geminiService;

    public AssistantController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @PostMapping("/test")
    public Map<String, String> testGemini(
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Please provide a question."
            );
        }

        String answer = geminiService.askGemini(question);

        return Map.of(
                "question", question,
                "answer", answer
        );
    }
}
