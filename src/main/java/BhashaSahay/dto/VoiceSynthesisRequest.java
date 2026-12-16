package BhashaSahay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class VoiceSynthesisRequest {

    @NotBlank(message = "Text is required for speech generation.")
    @Size(max = 12000, message = "Text is too long for speech generation.")
    private String text;

    @NotBlank(message = "A supported language is required.")
    private String language;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
