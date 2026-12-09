
package BhashaSahay.service;

import BhashaSahay.dto.KnowledgeImportResponse;
import BhashaSahay.entity.GovernmentSource;
import BhashaSahay.entity.KnowledgeImportJob;
import BhashaSahay.repository.GovernmentSourceRepository;
import BhashaSahay.repository.KnowledgeImportJobRepository;

import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class GovernmentKnowledgeImportService {

    private static final int MAX_CONTENT_BYTES = 2 * 1024 * 1024;

    private final GovernmentSourceRepository sourceRepository;
    private final KnowledgeImportJobRepository jobRepository;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public GovernmentKnowledgeImportService(
            GovernmentSourceRepository sourceRepository,
            KnowledgeImportJobRepository jobRepository
    ) {
        this.sourceRepository = sourceRepository;
        this.jobRepository = jobRepository;
    }

    public KnowledgeImportResponse importSource(Long sourceId) {

        GovernmentSource source = sourceRepository.findById(sourceId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Government source not found: " + sourceId
                        )
                );

        if (!Boolean.TRUE.equals(source.getActive())) {
            throw new IllegalArgumentException(
                    "This government source is inactive"
            );
        }

        URI uri = validateSourceUrl(source.getBaseUrl());

        KnowledgeImportJob job = new KnowledgeImportJob();
        job.setSourceId(source.getId());
        job.setSourceName(source.getSourceName());
        job.setFetchedUrl(uri.toString());
        job.setStatus("PENDING");

        job = jobRepository.save(job);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(30))
                    .header(
                            "User-Agent",
                            "BhashaSahayKnowledgeImporter/1.0"
                    )
                    .header(
                            "Accept",
                            "text/html,application/json,text/csv,*/*"
                    )
                    .GET()
                    .build();

            HttpResponse<InputStream> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );

            job.setHttpStatus(response.statusCode());

            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("unknown");

            job.setContentType(contentType);

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                response.body().close();

                throw new IllegalStateException(
                        "Source returned HTTP " + response.statusCode()
                );
            }

            byte[] content;

            try (InputStream input = response.body()) {
                content = input.readNBytes(MAX_CONTENT_BYTES + 1);
            }

            if (content.length > MAX_CONTENT_BYTES) {
                throw new IllegalStateException(
                        "Downloaded content exceeds the 2 MB import limit"
                );
            }

            String rawContent = new String(
                    content,
                    StandardCharsets.UTF_8
            );

            if (rawContent.isBlank()) {
                throw new IllegalStateException(
                        "The government source returned empty content"
                );
            }

            job.setRawContent(rawContent);
            job.setContentLength((long) content.length);
            job.setStatus("FETCHED");
            job.setErrorMessage(null);

            source.setLastCheckedAt(LocalDateTime.now());
            sourceRepository.save(source);

        } catch (Exception exception) {

            job.setStatus("FAILED");

            String message = exception.getMessage();

            job.setErrorMessage(
                    message == null
                            ? "Unable to fetch government source"
                            : message.substring(
                            0,
                            Math.min(message.length(), 1900)
                    )
            );
        }

        job.setFetchedAt(LocalDateTime.now());

        return mapResponse(jobRepository.save(job));
    }

    public List<KnowledgeImportResponse> getAllJobs() {

        return jobRepository.findAllByOrderByFetchedAtDesc()
                .stream()
                .map(this::mapResponse)
                .toList();
    }

    public List<KnowledgeImportResponse> getJobsBySource(Long sourceId) {

        if (!sourceRepository.existsById(sourceId)) {
            throw new IllegalArgumentException(
                    "Government source not found: " + sourceId
            );
        }

        return jobRepository
                .findBySourceIdOrderByFetchedAtDesc(sourceId)
                .stream()
                .map(this::mapResponse)
                .toList();
    }

    private URI validateSourceUrl(String url) {

        try {
            URI uri = URI.create(url);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null
                    || uri.getFragment() != null) {

                throw new IllegalArgumentException(
                        "Only valid HTTPS source URLs are allowed"
                );
            }

            URI registeredUri = URI.create(url);

            if (!uri.getHost().equalsIgnoreCase(
                    registeredUri.getHost()
            )) {
                throw new IllegalArgumentException(
                        "Source hostname validation failed"
                );
            }

            return uri;

        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid government source URL: " + url,
                    exception
            );
        }
    }

    private KnowledgeImportResponse mapResponse(
            KnowledgeImportJob job
    ) {
        KnowledgeImportResponse response =
                new KnowledgeImportResponse();

        response.setId(job.getId());
        response.setSourceId(job.getSourceId());
        response.setSourceName(job.getSourceName());
        response.setFetchedUrl(job.getFetchedUrl());
        response.setContentType(job.getContentType());
        response.setHttpStatus(job.getHttpStatus());
        response.setContentLength(job.getContentLength());
        response.setStatus(job.getStatus());
        response.setErrorMessage(job.getErrorMessage());
        response.setFetchedAt(job.getFetchedAt());

        return response;
    }
}
