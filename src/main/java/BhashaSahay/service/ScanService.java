
package BhashaSahay.service;

import BhashaSahay.dto.ScanResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class ScanService {

    private final SarvamDocumentService documentService;
    private final GeminiService geminiService;
    private final SarvamService sarvamService;

    public ScanService(
            SarvamDocumentService documentService,
            GeminiService geminiService,
            SarvamService sarvamService) {

        this.documentService = documentService;
        this.geminiService = geminiService;
        this.sarvamService = sarvamService;
    }

    public ScanResponse scanImage(
            MultipartFile image,
            String requestedLanguage) {

        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please capture or select an image."
            );
        }

        if (image.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Image must be smaller than 10 MB."
            );
        }

        String contentType = image.getContentType();

        if (contentType == null ||
                !(contentType.equalsIgnoreCase("image/jpeg")
                        || contentType.equalsIgnoreCase("image/png"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload a JPG or PNG image."
            );
        }

        String language = normalizeLanguage(requestedLanguage);

        try {
            // Step 1: Extract text using Sarvam Vision.
            String extractedText = documentService.extractText(
                    image,
                    language
            );

            // Step 2: Explain the extracted text using Gemini.
            String explanation = explainText(
                    extractedText,
                    language
            );

            // Step 3: Generate spoken explanation.
            List<String> audioChunks = new ArrayList<>();
            String ttsLanguage = null;
            String ttsSpeaker = null;

            try {
                SarvamService.SynthesisResult synthesis = sarvamService.synthesize(
                        explanation,
                        getSarvamLanguageCode(language)
                );
                audioChunks = synthesis.audioChunks();
                ttsLanguage = synthesis.languageCode();
                ttsSpeaker = synthesis.speaker();
            } catch (Exception ignored) {
                // Keep the text response available if audio fails.
            }

            return new ScanResponse(
                    extractedText,
                    explanation,
                    language,
                    audioChunks,
                    audioChunks.isEmpty() ? null : "audio/wav",
                    ttsLanguage,
                    ttsSpeaker
            );

        } catch (ResponseStatusException exception) {
            throw exception;

        }  catch (Exception exception) {

            exception.printStackTrace();

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to scan this image. Please check backend logs."
            );
        }
    }

    private String explainText(
            String extractedText,
            String language) {

        String languageName = switch (language) {
            case "te" -> "Telugu";
            case "hi" -> "Hindi";
            default -> "English";
        };

        String prompt = """
                You are BhashaSahay, a helpful government information assistant.

                The following text was extracted from a photograph of a
                government notice, board, or document.

                Explain the meaning of this text in simple %s.
                Use clear language suitable for elderly citizens.

                Explain:
                1. What the notice or document is about.
                2. Who it may concern.
                3. What action the reader may need to take, if the text says so.
                4. Any dates, amounts, office names, or contact details
                   that are clearly visible.

                Important rules:
                - Use only information supported by the extracted text.
                - Do not invent deadlines, eligibility rules, benefits,
                  fees, addresses, or application procedures.
                - If something is unclear or missing, say that it is not
                  clearly visible in the photograph.
                - Explain that the original notice or issuing office
                  should be consulted for confirmation.

                Extracted text:
                %s
                """.formatted(languageName, extractedText);

        String answer = geminiService.askGemini(prompt);

        if (answer == null || answer.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The assistant could not explain the scanned text."
            );
        }

        return answer;
    }

    private String normalizeLanguage(String language) {

        if (language == null) {
            return "en";
        }

        return switch (language.trim().toLowerCase()) {
            case "te", "te-in", "telugu" -> "te";
            case "hi", "hi-in", "hindi" -> "hi";
            default -> "en";
        };
    }

    private String getSarvamLanguageCode(String language) {

        return switch (language) {
            case "te" -> "te-IN";
            case "hi" -> "hi-IN";
            default -> "en-IN";
        };
    }
}
