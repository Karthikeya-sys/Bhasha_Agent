
package BhashaSahay.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    private static final Logger logger =
            LoggerFactory.getLogger(GeminiService.class);

    private static final int MAX_OUTPUT_TOKENS = 4096;

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.model}")
    private String primaryModel;

    @Value("${gemini.fallback-model}")
    private String fallbackModel;

    private final RestClient restClient = RestClient.create();

    public String askGemini(String question) {

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", question)
                                )
                        )
                ),
                "generationConfig", Map.of(
                        "maxOutputTokens", MAX_OUTPUT_TOKENS,
                        "temperature", 0.2
                )
        );

        // First attempt: primary model.
        try {
            String answer = generateContent(primaryModel, requestBody);

            logger.info(
                    "Gemini answered successfully using primary model: {}",
                    primaryModel
            );

            return answer;

        } catch (RestClientResponseException e) {

            int status = e.getStatusCode().value();

            if (!shouldUseFallback(status)) {
                logger.error(
                        "Gemini primary model failed with non-retryable status {}.",
                        status
                );

                throw createApiException(status, e);
            }

            logger.warn(
                    "Primary Gemini model {} returned HTTP {}. "
                            + "Switching to fallback model {}.",
                    primaryModel,
                    status,
                    fallbackModel
            );

        } catch (ResourceAccessException e) {

            logger.warn(
                    "Could not connect to primary Gemini model {}. "
                            + "Switching to fallback model {}.",
                    primaryModel,
                    fallbackModel
            );
        }

        // Second attempt: fallback model.
        try {

            String answer = generateContent(fallbackModel, requestBody);

            logger.info(
                    "Gemini answered successfully using fallback model: {}",
                    fallbackModel
            );

            return answer;

        } catch (RestClientResponseException e) {

            logger.error(
                    "Both Gemini models failed. Fallback model {} returned HTTP {}.",
                    fallbackModel,
                    e.getStatusCode().value()
            );

            throw createApiException(e.getStatusCode().value(), e);

        } catch (ResourceAccessException e) {

            logger.error(
                    "Both Gemini models are unreachable.",
                    e
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI assistant is currently unreachable. "
                            + "Please try again shortly."
            );
        }
    }

    private String generateContent(
            String modelName,
            Map<String, Object> requestBody
    ) {

        Map<?, ?> response = restClient.post()
                .uri(
                        "https://generativelanguage.googleapis.com/v1beta/models/"
                                + modelName
                                + ":generateContent"
                )
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Gemini returned an empty response."
            );
        }

        Object candidatesObject = response.get("candidates");

        if (!(candidatesObject instanceof List<?> candidates)
                || candidates.isEmpty()) {

            throw new IllegalStateException(
                    "Gemini returned no answer."
            );
        }

        Object candidateObject = candidates.get(0);

        if (!(candidateObject instanceof Map<?, ?> candidate)) {
            throw new IllegalStateException(
                    "Gemini returned an invalid candidate."
            );
        }

        Object contentObject = candidate.get("content");

        if (!(contentObject instanceof Map<?, ?> content)) {
            throw new IllegalStateException(
                    "Gemini response content was empty."
            );
        }

        Object partsObject = content.get("parts");

        if (!(partsObject instanceof List<?> parts)
                || parts.isEmpty()) {

            throw new IllegalStateException(
                    "Gemini response contained no text."
            );
        }

        StringBuilder answer = new StringBuilder();

        for (Object partObject : parts) {

            if (partObject instanceof Map<?, ?> part) {

                Object text = part.get("text");

                if (text instanceof String textValue) {
                    answer.append(textValue);
                }
            }
        }

        String result = answer.toString().trim();

        if (result.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty text answer."
            );
        }

        return result;
    }

    private boolean shouldUseFallback(int status) {

        return status == 404
                || status == 429
                || status == 500
                || status == 502
                || status == 503
                || status == 504;
    }

    private ResponseStatusException createApiException(
            int status,
            RestClientResponseException exception
    ) {

        HttpStatus responseStatus =
                status == 429
                        ? HttpStatus.TOO_MANY_REQUESTS
                        : status == 401 || status == 403
                        ? HttpStatus.valueOf(status)
                        : HttpStatus.SERVICE_UNAVAILABLE;

        logger.error(
                "Gemini request failed. HTTP status: {}. Response: {}",
                status,
                exception.getResponseBodyAsString()
        );

        return new ResponseStatusException(
                responseStatus,
                "The AI assistant is temporarily unavailable. "
                        + "Please try again shortly."
        );
    }
}
