
package BhashaSahay.dto;

public class SchemeAssistantResponse {

    private String question;
    private String answer;
    private int schemesConsidered;

    public SchemeAssistantResponse(
            String question,
            String answer,
            int schemesConsidered) {

        this.question = question;
        this.answer = answer;
        this.schemesConsidered = schemesConsidered;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public int getSchemesConsidered() {
        return schemesConsidered;
    }
}
