
package BhashaSahay.service;

import BhashaSahay.dto.ContextAnalysisResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;


import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ContextExtractionService {

    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public ContextExtractionService(
            GeminiService geminiService,
            ObjectMapper objectMapper) {

        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
    }

    public ContextAnalysisResponse analyzeQuestion(String question) {

        String prompt = """
                You are the intent classification and context extraction
                engine for BhashaSahay, a government assistance platform.

                Analyze the user's question and return ONLY one valid JSON
                object. Do not use Markdown or code fences.

                Classify the user's intent using exactly one of these values:

                SCHEME_DISCOVERY:
                The user wants to discover government schemes.

                ELIGIBILITY_CHECK:
                The user wants to know whether they qualify for a scheme
                or wants their eligibility checked.

                SCHEME_INFORMATION:
                The user wants details about a particular government scheme.

                GOVERNMENT_SERVICE:
                The user wants help with a government service such as
                voter ID registration, Aadhaar-related services,
                certificates or other government procedures.

                GENERAL_ASSISTANCE:
                The question does not fit the above categories.

                EXTRACTION RULES:

                1. Extract age only when explicitly mentioned.
                2. Extract gender only when explicitly mentioned.
                3. Extract annual income only when explicitly mentioned.
                4. Extract occupation only when explicitly mentioned.
                5. Extract state and district only when explicitly mentioned.
                6. Never guess or invent missing personal details.
                7. Convert annual income to a numeric INR amount.
                8. Identify the language used by the user.
                9. Identify the requested scheme if a specific scheme is named.
                10. Identify the requested government service when applicable.
                11. Add important missing details to missingInformation.
                12. A voter ID request must be classified as GOVERNMENT_SERVICE,
                    not as SCHEME_DISCOVERY.
                13. If the user asks in Telugu or Hindi, identify that language
                    correctly.

                Return this exact JSON structure:

                {
                  "intent": "GOVERNMENT_SERVICE",
                  "language": "English",
                  "age": 18,
                  "gender": null,
                  "annualIncome": null,
                  "occupation": null,
                  "state": null,
                  "district": null,
                  "requestedScheme": null,
                  "requestedService": "Voter ID registration",
                  "missingInformation": []
                }

                Replace the example values with the actual extracted values.
                Use JSON null for unknown values.
                Use an array for missingInformation.

                USER QUESTION:
                """ + question;

        try {
            String geminiResponse = geminiService.askGemini(prompt);

            return parseGeminiResponse(question, geminiResponse);

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to analyze the question using the AI service."
            );
        }
    }

    private ContextAnalysisResponse parseGeminiResponse(
            String question,
            String response) throws Exception {

        if (response == null || response.isBlank()) {
            throw new IllegalArgumentException(
                    "Gemini returned an empty response."
            );
        }

        // Remove Markdown fences if Gemini includes them
        String cleaned = response.trim()
                .replaceAll("(?s)^```(?:json)?\\s*", "")
                .replaceAll("\\s*```$", "")
                .trim();

        // Extract the JSON object if extra text is returned
        int firstBrace = cleaned.indexOf('{');
        int lastBrace = cleaned.lastIndexOf('}');

        if (firstBrace < 0 || lastBrace <= firstBrace) {
            throw new IllegalArgumentException(
                    "Gemini did not return valid JSON."
            );
        }

        String json = cleaned.substring(firstBrace, lastBrace + 1);

        JsonNode root = objectMapper.readTree(json);

        ContextAnalysisResponse result = new ContextAnalysisResponse();

        result.setQuestion(question);
        result.setIntent(readText(root, "intent"));
        result.setLanguage(readText(root, "language"));

        result.setAge(readInteger(root, "age"));
        result.setGender(readText(root, "gender"));

        result.setAnnualIncome(readDecimal(root, "annualIncome"));
        result.setOccupation(readText(root, "occupation"));

        result.setState(readText(root, "state"));
        result.setDistrict(readText(root, "district"));

        result.setRequestedScheme(readText(root, "requestedScheme"));
        result.setRequestedService(readText(root, "requestedService"));

        List<String> missing = new ArrayList<>();

        JsonNode missingNode = root.path("missingInformation");

        if (missingNode.isArray()) {
            for (JsonNode item : missingNode) {
                if (item.isTextual()) {
                    missing.add(item.asText());
                }
            }
        }

        result.setMissingInformation(missing);

        if (result.getIntent() == null || result.getLanguage() == null) {
            throw new IllegalArgumentException(
                    "Gemini response is missing required classification fields."
            );
        }

        return result;
    }

    private String readText(JsonNode root, String field) {
        JsonNode node = root.get(field);

        if (node == null || node.isNull() || !node.isValueNode()) {
            return null;
        }

        String value = node.asText().trim();

        if (value.isBlank() || value.equalsIgnoreCase("null")) {
            return null;
        }

        return value;
    }

    private Integer readInteger(JsonNode root, String field) {
        JsonNode node = root.get(field);

        if (node == null || node.isNull()) {
            return null;
        }

        if (node.canConvertToInt()) {
            return node.asInt();
        }

        return null;
    }

    private BigDecimal readDecimal(JsonNode root, String field) {
        JsonNode node = root.get(field);

        if (node == null || node.isNull()) {
            return null;
        }

        if (node.isNumber()) {
            return node.decimalValue();
        }

        if (node.isTextual()) {
            try {
                return new BigDecimal(
                        node.asText().replace(",", "").trim()
                );
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }
}
