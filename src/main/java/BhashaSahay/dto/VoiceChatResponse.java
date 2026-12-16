
package BhashaSahay.dto;

import java.util.List;

public class VoiceChatResponse {

    private String transcript;
    private String language;
    private String intent;
    private String answer;
    private List<String> audioChunksBase64;
    private String audioContentType;

    public VoiceChatResponse() {
    }

    public VoiceChatResponse(
            String transcript,
            String language,
            String intent,
            String answer,
            List<String> audioChunksBase64,
            String audioContentType) {

        this.transcript = transcript;
        this.language = language;
        this.intent = intent;
        this.answer = answer;
        this.audioChunksBase64 = audioChunksBase64;
        this.audioContentType = audioContentType;
    }

    public String getTranscript() {
        return transcript;
    }

    public void setTranscript(String transcript) {
        this.transcript = transcript;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<String> getAudioChunksBase64() {
        return audioChunksBase64;
    }

    public void setAudioChunksBase64(List<String> audioChunksBase64) {
        this.audioChunksBase64 = audioChunksBase64;
    }

    public String getAudioContentType() {
        return audioContentType;
    }

    public void setAudioContentType(String audioContentType) {
        this.audioContentType = audioContentType;
    }
}
