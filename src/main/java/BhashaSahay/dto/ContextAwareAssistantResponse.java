
package BhashaSahay.dto;

public class ContextAwareAssistantResponse {

    private String intent;
    private String language;
    private ContextAnalysisResponse extractedContext;
    private String answer;

    public ContextAwareAssistantResponse() {
    }

    public ContextAwareAssistantResponse(
            String intent,
            String language,
            ContextAnalysisResponse extractedContext,
            String answer) {

        this.intent = intent;
        this.language = language;
        this.extractedContext = extractedContext;
        this.answer = answer;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public ContextAnalysisResponse getExtractedContext() {
        return extractedContext;
    }

    public void setExtractedContext(ContextAnalysisResponse extractedContext) {
        this.extractedContext = extractedContext;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}
