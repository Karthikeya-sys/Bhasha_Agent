package BhashaSahay.dto;

import java.util.List;

public record VoiceSynthesisResponse(
        String language,
        String speaker,
        List<String> audioChunks,
        String audioContentType) {
}
