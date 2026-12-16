
package BhashaSahay.controller;

import BhashaSahay.dto.ContextAwareAssistantResponse;
import BhashaSahay.dto.VoiceChatResponse;
import BhashaSahay.dto.VoiceSynthesisRequest;
import BhashaSahay.dto.VoiceSynthesisResponse;
import BhashaSahay.service.ContextAwareAssistantService;
import BhashaSahay.service.SarvamService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/voice")
@CrossOrigin(origins = "http://localhost:5173")
public class VoiceController {

    private final SarvamService sarvamService;
    private final ContextAwareAssistantService assistantService;

    public VoiceController(
            SarvamService sarvamService,
            ContextAwareAssistantService assistantService) {

        this.sarvamService = sarvamService;
        this.assistantService = assistantService;
    }

    @PostMapping(
            value = "/chat",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public VoiceChatResponse voiceChat(
            @RequestPart("audio") MultipartFile audio,
            @RequestParam(value = "language", defaultValue = "unknown") String language) {

        if (audio == null || audio.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide an audio recording."
            );
        }

        if (audio.getSize() > 15 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Audio recording is too large."
            );
        }

        // Step 1: Convert the recorded audio into text.
            SarvamService.SpeechResult speechResult =
                    sarvamService.transcribe(audio, language);

        String transcript = speechResult.getTranscript();
        String detectedLanguage = speechResult.getLanguageCode();

        // Step 2: Process the transcript using the existing assistant.
        ContextAwareAssistantResponse assistantResponse =
                assistantService.processQuestion(transcript);

        String answer = assistantResponse.getAnswer();

        // Prefer the language used by the assistant's written answer.
        String ttsLanguage = resolveTtsLanguage(
                assistantResponse.getLanguage()
        );

// Use detected speech language only if assistant language is unavailable.
        if (ttsLanguage == null) {
            ttsLanguage = resolveTtsLanguage(detectedLanguage);
        }

        // Step 4: Generate speech for the answer.
        List<String> audioChunks = ttsLanguage == null
                ? List.of()
                : sarvamService.generateSpeech(answer, ttsLanguage);

        return new VoiceChatResponse(
                transcript,
                detectedLanguage,
                assistantResponse.getIntent(),
                answer,
                audioChunks,
                audioChunks.isEmpty() ? null : "audio/wav"
        );
    }

    @PostMapping("/speak")
    public VoiceSynthesisResponse synthesize(
            @Valid @RequestBody VoiceSynthesisRequest request) {

        String language = resolveTtsLanguage(request.getLanguage());

        if (language == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Speech is available only in English, Telugu, or Hindi."
            );
        }

        SarvamService.SynthesisResult result = sarvamService.synthesize(
                request.getText(),
                language
        );

        if (result.audioChunks().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Speech generation did not return audio."
            );
        }

        return new VoiceSynthesisResponse(
                result.languageCode(),
                result.speaker(),
                result.audioChunks(),
                "audio/wav"
        );
    }

    private String resolveTtsLanguage(String language) {

        if (language == null || language.isBlank()) {
            return null;
        }

        String normalized = language.trim().toLowerCase();

        if (normalized.startsWith("te")
                || normalized.contains("telugu")) {
            return "te-IN";
        }

        if (normalized.startsWith("hi")
                || normalized.contains("hindi")) {
            return "hi-IN";
        }

        if (normalized.startsWith("en")
                || normalized.contains("english")) {
            return "en-IN";
        }

        return null;
    }
}
