
package BhashaSahay.service;

import tools.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SarvamService {

    private final RestClient restClient;
    private final String apiKey;

    public SarvamService(
            @Value("${sarvam.api-key:}") String apiKey,
            @Value("${sarvam.api.base-url:https://api.sarvam.ai}") String baseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();

        this.apiKey = apiKey;
    }

    // ---------------------------------------------------------
    // SPEECH TO TEXT
    // ---------------------------------------------------------

    public SpeechResult transcribe(MultipartFile audio) {
        return transcribe(audio, "unknown");
    }

    public SpeechResult transcribe(
            MultipartFile audio,
            String requestedLanguage) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Sarvam API key is not configured on the backend."
            );
        }

        if (audio == null || audio.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please record your question before submitting."
            );
        }

        try {
            final String audioFilename =
                    audio.getOriginalFilename() == null
                            || audio.getOriginalFilename().isBlank()
                            ? "recording.webm"
                            : audio.getOriginalFilename();

            MediaType audioType = MediaType.APPLICATION_OCTET_STREAM;

            if (audio.getContentType() != null) {
                try {
                    audioType = MediaType.parseMediaType(
                            audio.getContentType()
                    );
                } catch (Exception ignored) {
                    // Use the default content type.
                }
            }

            ByteArrayResource audioResource =
                    new ByteArrayResource(audio.getBytes()) {
                        @Override
                        public String getFilename() {
                            return audioFilename;
                        }
                    };

            MultipartBodyBuilder bodyBuilder =
                    new MultipartBodyBuilder();

            bodyBuilder.part("file", audioResource)
                    .filename(audioFilename)
                    .contentType(audioType);

            bodyBuilder.part("model", "saaras:v4");
            bodyBuilder.part("mode", "transcribe");
            bodyBuilder.part(
                    "language_code",
                    resolveSttLanguage(requestedLanguage)
            );

            JsonNode response = restClient.post()
                    .uri("/speech-to-text")
                    .header("api-subscription-key", apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(bodyBuilder.build())
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Sarvam returned an empty transcription response."
                );
            }

            String transcript =
                    response.path("transcript").asText("");

            String languageCode =
                    response.path("language_code").asText("");

            if (transcript.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "No speech was detected. Please try recording again."
                );
            }

            return new SpeechResult(transcript, languageCode);

        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Speech recognition failed. Please try again."
            );
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to process the recorded audio."
            );
        }
    }

    // ---------------------------------------------------------
    // TEXT TO SPEECH
    // ---------------------------------------------------------

    public List<String> generateSpeech(
            String text,
            String languageCode) {

        return synthesize(text, languageCode).audioChunks();
    }

    public SynthesisResult synthesize(
            String text,
            String languageCode) {

        if (text == null || text.isBlank()
                || languageCode == null || languageCode.isBlank()) {
            return new SynthesisResult(languageCode, null, List.of());
        }

        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Sarvam API key is not configured on the backend."
            );
        }

        String selectedSpeaker = resolveSpeaker(languageCode);

        List<String> textChunks = splitText(text, 2300);
        List<String> audioChunks = new ArrayList<>();

        try {
            for (String chunk : textChunks) {

                Map<String, Object> request = Map.of(
                        "text", chunk,
                        "model", "bulbul:v4-flash",
                        "language_code", languageCode,
                        "speaker", selectedSpeaker
                );

                JsonNode response = restClient.post()
                        .uri("/text-to-speech")
                        .header("api-subscription-key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(JsonNode.class);

                JsonNode audios =
                        response == null ? null : response.path("audios");

                if (audios == null || !audios.isArray()
                        || audios.isEmpty()
                        || audios.get(0).asText().isBlank()) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_GATEWAY,
                            "Sarvam did not return generated speech."
                    );
                }

                audioChunks.add(audios.get(0).asText());
            }

            return new SynthesisResult(
                    languageCode,
                    selectedSpeaker,
                    audioChunks
            );

        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Speech generation failed. Please check the selected "
                            + "language and speaker configuration."
            );
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to generate the spoken response."
            );
        }
    }

    // ---------------------------------------------------------
    // LANGUAGE-SPECIFIC SPEAKER SELECTION
    // ---------------------------------------------------------

    private String resolveSpeaker(String languageCode) {

        String language = languageCode.trim().toLowerCase();

        if (language.startsWith("te")) {
            return "kavitha_te_conversation";
        }

        if (language.startsWith("hi")) {
            return "simran_hi_conversation";
        }

        if (language.startsWith("en")) {
            return "shubh_enhi_ads";
        }

        return "shubh_enhi_ads";
    }

    // ---------------------------------------------------------
    // SPLIT LONG ANSWERS
    // ---------------------------------------------------------

    private List<String> splitText(String text, int maxLength) {

        List<String> chunks = new ArrayList<>();
        String remaining = text.trim();

        while (remaining.length() > maxLength) {

            int splitAt = remaining.lastIndexOf(' ', maxLength);

            if (splitAt <= 0) {
                splitAt = maxLength;
            }

            chunks.add(remaining.substring(0, splitAt).trim());
            remaining = remaining.substring(splitAt).trim();
        }

        if (!remaining.isBlank()) {
            chunks.add(remaining);
        }

        return chunks;
    }

    // ---------------------------------------------------------
    // TRANSCRIPTION RESULT
    // ---------------------------------------------------------

    public static class SpeechResult {

        private final String transcript;
        private final String languageCode;

        public SpeechResult(String transcript, String languageCode) {
            this.transcript = transcript;
            this.languageCode = languageCode;
        }

        public String getTranscript() {
            return transcript;
        }

        public String getLanguageCode() {
            return languageCode;
        }
    }

    public record SynthesisResult(
            String languageCode,
            String speaker,
            List<String> audioChunks) {
    }
    private String resolveSttLanguage(String language) {
        if (language == null || language.isBlank()) {
            return "unknown";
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

        return "unknown";
    }
}
