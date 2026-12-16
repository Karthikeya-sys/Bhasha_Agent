
package BhashaSahay.dto;

import java.util.List;

public class ScanResponse {

    private String extractedText;
    private String explanation;
    private String language;
    private List<String> audioChunks;
    private String audioContentType;
    private String ttsLanguage;
    private String ttsSpeaker;

    public ScanResponse() {
    }

    // Retained for compatibility with any existing three-argument usage.
    public ScanResponse(
            String extractedText,
            String explanation,
            String language) {

        this.extractedText = extractedText;
        this.explanation = explanation;
        this.language = language;
    }

    // Used by the current ScanService.
    public ScanResponse(
            String extractedText,
            String explanation,
            String language,
            List<String> audioChunks,
            String audioContentType) {

        this.extractedText = extractedText;
        this.explanation = explanation;
        this.language = language;
        this.audioChunks = audioChunks;
        this.audioContentType = audioContentType;
    }

    public ScanResponse(
            String extractedText,
            String explanation,
            String language,
            List<String> audioChunks,
            String audioContentType,
            String ttsLanguage,
            String ttsSpeaker) {

        this(extractedText, explanation, language, audioChunks, audioContentType);
        this.ttsLanguage = ttsLanguage;
        this.ttsSpeaker = ttsSpeaker;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public List<String> getAudioChunks() {
        return audioChunks;
    }

    public void setAudioChunks(List<String> audioChunks) {
        this.audioChunks = audioChunks;
    }

    public String getAudioContentType() {
        return audioContentType;
    }

    public void setAudioContentType(String audioContentType) {
        this.audioContentType = audioContentType;
    }

    public String getTtsLanguage() {
        return ttsLanguage;
    }

    public void setTtsLanguage(String ttsLanguage) {
        this.ttsLanguage = ttsLanguage;
    }

    public String getTtsSpeaker() {
        return ttsSpeaker;
    }

    public void setTtsSpeaker(String ttsSpeaker) {
        this.ttsSpeaker = ttsSpeaker;
    }
}
