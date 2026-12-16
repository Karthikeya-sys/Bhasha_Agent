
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class SarvamDocumentService {

    private static final Logger logger =
            LoggerFactory.getLogger(SarvamDocumentService.class);

    private final RestClient restClient;
    private final String apiKey;

    public SarvamDocumentService(
            @Value("${sarvam.api-key:}") String apiKey,
            @Value("${sarvam.api.base-url:https://api.sarvam.ai}") String baseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();

        this.apiKey = apiKey;
    }

    public String extractText(
            MultipartFile image,
            String language) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Sarvam API key is not configured."
            );
        }

        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload an image."
            );
        }

        if (image.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Image must be smaller than 10 MB."
            );
        }

        try {
            String filename = image.getOriginalFilename();

            if (filename == null || filename.isBlank()) {
                filename = "scan.jpg";
            }

            final String uploadedFilename = filename;

            String contentType = image.getContentType();

            if (contentType == null ||
                    !(contentType.equalsIgnoreCase("image/jpeg")
                            || contentType.equalsIgnoreCase("image/png"))) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Please upload a JPG or PNG image."
                );
            }

            MediaType mediaType =
                    MediaType.parseMediaType(contentType);

            ByteArrayResource resource =
                    new ByteArrayResource(image.getBytes()) {
                        @Override
                        public String getFilename() {
                            return uploadedFilename;
                        }
                    };

            MultipartBodyBuilder builder =
                    new MultipartBodyBuilder();

            builder.part("file", resource)
                    .filename(uploadedFilename)
                    .contentType(mediaType);

            builder.part("output_format", "md");
            // Document AI uses `language`; `content_type` is not a Parse API field.
            builder.part("language", getDocumentLanguageCode(language));

            JsonNode jobResponse = restClient.post()
                    .uri("/doc-ai/v1/job/parse")
                    .header("api-subscription-key", apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(builder.build())
                    .retrieve()
                    .body(JsonNode.class);

            String jobId = jobResponse == null
                    ? ""
                    : jobResponse.path("job_id").asText("");

            if (jobId.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Sarvam did not return an OCR job ID."
                );
            }

            // Poll for OCR job completion.
            String status = "";

            for (int attempt = 0; attempt < 30; attempt++) {

                JsonNode statusResponse = restClient.get()
                        .uri("/doc-ai/v1/job/{jobId}/status", jobId)
                        .header("api-subscription-key", apiKey)
                        .retrieve()
                        .body(JsonNode.class);

                status = statusResponse == null
                        ? ""
                        : statusResponse.path("status").asText("");

                if ("completed".equalsIgnoreCase(status)
                        || "partially_completed".equalsIgnoreCase(status)
                        || "failed".equalsIgnoreCase(status)
                        || "rejected".equalsIgnoreCase(status)) {
                    break;
                }

                Thread.sleep(2000);
            }

            if (!"completed".equalsIgnoreCase(status)
                    && !"partially_completed".equalsIgnoreCase(status)) {

                throw new ResponseStatusException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "OCR processing failed or took too long. Please try again."
                );
            }

            // Retrieve OCR results.
            JsonNode results = restClient.get()
                    .uri("/doc-ai/v1/job/{jobId}/results", jobId)
                    .header("api-subscription-key", apiKey)
                    .retrieve()
                    .body(JsonNode.class);

            StringBuilder extractedText = new StringBuilder();

            JsonNode documents = results == null
                    ? null
                    : results.path("documents");

            if (documents != null && documents.isArray()) {

                for (JsonNode document : documents) {

                    JsonNode pages = document.path("pages");

                    if (!pages.isArray()) {
                        continue;
                    }

                    for (JsonNode page : pages) {

                        JsonNode blocks = page.path("blocks");

                        if (!blocks.isArray()) {
                            continue;
                        }

                        for (JsonNode block : blocks) {

                            String blockText =
                                    block.path("text").asText("");

                            if (!blockText.isBlank()) {
                                extractedText.append(blockText).append("\n");
                            }
                        }
                    }
                }
            }

            String finalText = extractedText.toString().trim();

            if (finalText.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "No readable text was found. Try a clearer photograph."
                );
            }

            return finalText;

        } catch (RestClientResponseException exception) {

            logger.warn(
                    "Sarvam OCR request failed with HTTP status {}.",
                    exception.getStatusCode().value()
            );

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The OCR provider could not process this image. "
                            + "Please try a clear JPG or PNG image."
            );

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "OCR processing was interrupted."
            );

        } catch (Exception exception) {

            logger.error("Sarvam OCR processing failed.", exception);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "The uploaded image could not be processed. "
                            + "Please try a clear JPG or PNG image."
            );
        }
    }

    private String getDocumentLanguageCode(String language) {

        return switch (language) {
            case "te" -> "te-IN";
            case "hi" -> "hi-IN";
            default -> "en-IN";
        };
    }
}
