
package BhashaSahay.service;

import BhashaSahay.entity.ImportedKnowledgeRecord;
import BhashaSahay.entity.KnowledgeImportJob;
import BhashaSahay.repository.ImportedKnowledgeRecordRepository;
import BhashaSahay.repository.KnowledgeImportJobRepository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

import java.io.StringReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class GovernmentKnowledgeExtractionService {

    private final KnowledgeImportJobRepository importJobRepository;
    private final ImportedKnowledgeRecordRepository recordRepository;
    private final ObjectMapper objectMapper;

    public GovernmentKnowledgeExtractionService(
            KnowledgeImportJobRepository importJobRepository,
            ImportedKnowledgeRecordRepository recordRepository,
            ObjectMapper objectMapper) {

        this.importJobRepository = importJobRepository;
        this.recordRepository = recordRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<ImportedKnowledgeRecord> extract(Long jobId) {

        KnowledgeImportJob job = importJobRepository.findById(jobId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Import job not found: " + jobId));

        if (!"FETCHED".equalsIgnoreCase(job.getStatus())) {
            throw new IllegalStateException(
                    "Only successfully fetched import jobs can be extracted.");
        }

        String content = job.getRawContent();

        if (content == null || content.isBlank()) {
            throw new IllegalStateException(
                    "The selected import job has no stored content.");
        }

        String contentType = job.getContentType() == null
                ? ""
                : job.getContentType().toLowerCase(Locale.ROOT);

        List<ImportedKnowledgeRecord> candidates;

        String trimmedContent = content.trim();

        if (contentType.contains("json")
                || trimmedContent.startsWith("{")
                || trimmedContent.startsWith("[")) {

            candidates = extractFromJson(job, content);

        } else if (contentType.contains("csv")) {

            candidates = extractFromCsv(job, content);

        } else if (contentType.contains("html")
                || trimmedContent.toLowerCase(Locale.ROOT).startsWith("<!doctype html")
                || trimmedContent.toLowerCase(Locale.ROOT).startsWith("<html")) {

            candidates = extractFromHtml(job, content);

        } else {
            throw new IllegalArgumentException(
                    "Unsupported content format: " + contentType);
        }

        List<ImportedKnowledgeRecord> savedRecords = new ArrayList<>();

        for (ImportedKnowledgeRecord candidate : candidates) {

            if (candidate.getTitle() == null
                    || candidate.getTitle().isBlank()) {
                continue;
            }

            if (!recordRepository.existsByFingerprint(
                    candidate.getFingerprint())) {

                savedRecords.add(recordRepository.save(candidate));
            }
        }

        return savedRecords;
    }

    private List<ImportedKnowledgeRecord> extractFromJson(
            KnowledgeImportJob job,
            String content) {

        List<ImportedKnowledgeRecord> records = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(content);
            collectJsonRecords(job, root, records);

        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Unable to parse JSON content: "
                            + exception.getMessage());
        }

        return records;
    }

    private void collectJsonRecords(
            KnowledgeImportJob job,
            JsonNode node,
            List<ImportedKnowledgeRecord> records) {

        if (node == null) {
            return;
        }

        if (node.isObject()) {

            String title = getJsonValue(node,
                    "name", "title", "schemeName",
                    "scheme_name", "serviceName",
                    "service_name", "heading");

            String description = getJsonValue(node,
                    "description", "details", "summary",
                    "about", "benefits");

            String category = getJsonValue(node,
                    "category", "schemeCategory",
                    "scheme_category", "type");

            String authority = getJsonValue(node,
                    "authority", "department",
                    "ministry", "organization",
                    "organisation");

            String officialUrl = getJsonValue(node,
                    "officialUrl", "official_url",
                    "website", "url", "link");

            boolean hasUsefulMetadata =
                    description != null
                            || category != null
                            || officialUrl != null
                            || authority != null;

            if (title != null && hasUsefulMetadata) {

                String rawData = node.toString();

                records.add(createRecord(
                        job,
                        title,
                        description,
                        category,
                        authority,
                        officialUrl,
                        rawData));
            }

            Iterator<JsonNode> children = node.elements();

            while (children.hasNext()) {
                collectJsonRecords(job, children.next(), records);
            }

        } else if (node.isArray()) {

            for (JsonNode child : node) {
                collectJsonRecords(job, child, records);
            }
        }
    }

    private String getJsonValue(
            JsonNode node,
            String... fieldNames) {

        for (String fieldName : fieldNames) {

            JsonNode value = node.get(fieldName);

            if (value != null && value.isValueNode()) {

                String result = value.asText();

                if (result != null && !result.isBlank()) {
                    return result.trim();
                }
            }
        }

        return null;
    }

    private List<ImportedKnowledgeRecord> extractFromCsv(
            KnowledgeImportJob job,
            String content) {

        List<ImportedKnowledgeRecord> records = new ArrayList<>();

        List<List<String>> rows = parseCsv(content);

        if (rows.size() < 2) {
            return records;
        }

        List<String> headers = rows.get(0);

        for (int i = 1; i < rows.size(); i++) {

            List<String> row = rows.get(i);

            String title = getCsvValue(row, headers,
                    "name", "title", "scheme_name",
                    "schemename", "service_name",
                    "servicename");

            if (title == null || title.isBlank()) {
                continue;
            }

            String description = getCsvValue(row, headers,
                    "description", "details", "summary",
                    "benefits");

            String category = getCsvValue(row, headers,
                    "category", "scheme_category", "type");

            String authority = getCsvValue(row, headers,
                    "authority", "department", "ministry");

            String officialUrl = getCsvValue(row, headers,
                    "official_url", "officialurl",
                    "website", "url", "link");

            records.add(createRecord(
                    job,
                    title,
                    description,
                    category,
                    authority,
                    officialUrl,
                    String.join(",", row)));
        }

        return records;
    }

    private List<List<String>> parseCsv(String content) {

        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        boolean insideQuotes = false;

        for (int i = 0; i < content.length(); i++) {

            char character = content.charAt(i);

            if (character == '"') {

                if (insideQuotes
                        && i + 1 < content.length()
                        && content.charAt(i + 1) == '"') {

                    field.append('"');
                    i++;

                } else {
                    insideQuotes = !insideQuotes;
                }

            } else if (character == ',' && !insideQuotes) {

                currentRow.add(field.toString().trim());
                field.setLength(0);

            } else if ((character == '\n' || character == '\r')
                    && !insideQuotes) {

                if (character == '\r'
                        && i + 1 < content.length()
                        && content.charAt(i + 1) == '\n') {
                    i++;
                }

                currentRow.add(field.toString().trim());
                field.setLength(0);

                if (!currentRow.isEmpty()) {
                    rows.add(currentRow);
                }

                currentRow = new ArrayList<>();

            } else {
                field.append(character);
            }
        }

        if (field.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(field.toString().trim());
            rows.add(currentRow);
        }

        return rows;
    }

    private String getCsvValue(
            List<String> row,
            List<String> headers,
            String... possibleNames) {

        for (int i = 0; i < headers.size(); i++) {

            String header = headers.get(i)
                    .trim()
                    .toLowerCase(Locale.ROOT)
                    .replace(" ", "")
                    .replace("-", "");

            for (String possibleName : possibleNames) {

                String expected = possibleName
                        .toLowerCase(Locale.ROOT)
                        .replace(" ", "")
                        .replace("-", "");

                if (header.equals(expected)
                        && i < row.size()) {

                    String value = row.get(i);

                    return value == null || value.isBlank()
                            ? null
                            : value.trim();
                }
            }
        }

        return null;
    }

    private List<ImportedKnowledgeRecord> extractFromHtml(
            KnowledgeImportJob job,
            String html) {

        List<ImportedKnowledgeRecord> records = new ArrayList<>();

        try {

            HTMLEditorKit.ParserCallback callback =
                    new HTMLEditorKit.ParserCallback() {

                        private String currentHref;
                        private StringBuilder currentText;

                        @Override
                        public void handleStartTag(
                                HTML.Tag tag,
                                MutableAttributeSet attributes,
                                int position) {

                            if (tag == HTML.Tag.A) {

                                Object href = attributes.getAttribute(
                                        HTML.Attribute.HREF);

                                currentHref = href == null
                                        ? null
                                        : href.toString();

                                currentText = new StringBuilder();
                            }
                        }

                        @Override
                        public void handleText(
                                char[] data,
                                int position) {

                            if (currentText != null) {
                                currentText.append(data).append(" ");
                            }
                        }

                        @Override
                        public void handleEndTag(
                                HTML.Tag tag,
                                int position) {

                            if (tag == HTML.Tag.A
                                    && currentText != null) {

                                String title = currentText.toString().trim();

                                if (isRelevantGovernmentLink(title)) {

                                    String officialUrl =
                                            resolveUrl(
                                                    job.getFetchedUrl(),
                                                    currentHref);

                                    records.add(createRecord(
                                            job,
                                            title,
                                            null,
                                            null,
                                            null,
                                            officialUrl,
                                            "HTML link: " + title
                                                    + " | URL: " + officialUrl));
                                }

                                currentHref = null;
                                currentText = null;
                            }
                        }
                    };

            new ParserDelegator().parse(
                    new StringReader(html),
                    callback,
                    true);

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Unable to parse HTML content: "
                            + exception.getMessage());
        }

        return records;
    }

    private boolean isRelevantGovernmentLink(String title) {

        if (title == null || title.isBlank()) {
            return false;
        }

        String value = title.toLowerCase(Locale.ROOT);

        String[] keywords = {
                "scheme", "yojana", "pension",
                "scholarship", "subsidy", "welfare",
                "benefit", "government service",
                "citizen service", "application",
                "ration", "farmer", "housing",
                "healthcare", "health scheme",
                "women empowerment", "disability"
        };

        for (String keyword : keywords) {

            if (value.contains(keyword)) {
                return true;
            }
        }

        return false;
    }

    private String resolveUrl(
            String baseUrl,
            String link) {

        if (link == null || link.isBlank()) {
            return baseUrl;
        }

        try {
            return URI.create(baseUrl)
                    .resolve(link)
                    .toString();

        } catch (Exception exception) {
            return baseUrl;
        }
    }

    private ImportedKnowledgeRecord createRecord(
            KnowledgeImportJob job,
            String title,
            String description,
            String category,
            String authority,
            String officialUrl,
            String rawData) {

        ImportedKnowledgeRecord record =
                new ImportedKnowledgeRecord();

        String recordType = detectRecordType(
                title,
                description,
                category);

        String jurisdiction =
                detectJurisdiction(job.getFetchedUrl());

        record.setImportJobId(job.getId());
        record.setSourceId(job.getSourceId());
        record.setRecordType(recordType);
        record.setTitle(title.trim());
        record.setDescription(description);
        record.setCategory(category);
        record.setAuthority(authority);
        record.setJurisdiction(jurisdiction);
        record.setOfficialUrl(officialUrl);
        record.setReviewStatus("PENDING_REVIEW");
        record.setRawData(rawData);

        record.setFingerprint(generateFingerprint(
                recordType,
                title,
                jurisdiction));

        return record;
    }

    private String detectRecordType(
            String title,
            String description,
            String category) {

        String text = (
                safe(title) + " "
                        + safe(description) + " "
                        + safe(category)
        ).toLowerCase(Locale.ROOT);

        if (text.contains("scheme")
                || text.contains("yojana")
                || text.contains("pension")
                || text.contains("scholarship")
                || text.contains("subsidy")) {

            return "SCHEME";
        }

        if (text.contains("service")
                || text.contains("certificate")
                || text.contains("registration")
                || text.contains("application")) {

            return "GOVERNMENT_SERVICE";
        }

        return "UNKNOWN";
    }

    private String detectJurisdiction(String url) {

        if (url == null) {
            return "UNKNOWN";
        }

        String value = url.toLowerCase(Locale.ROOT);

        if (value.contains("telangana.gov.in")
                || value.contains("telangana")) {
            return "TELANGANA";
        }

        if (value.contains("india.gov.in")
                || value.contains("myscheme.gov.in")) {
            return "CENTRAL";
        }

        return "UNKNOWN";
    }

    private String generateFingerprint(
            String recordType,
            String title,
            String jurisdiction) {

        try {

            String normalized = (
                    safe(recordType) + "|"
                            + safe(title).toLowerCase(Locale.ROOT)
                            .replaceAll("[^a-z0-9]", "")
                            + "|"
                            + safe(jurisdiction)
            );

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    normalized.getBytes(StandardCharsets.UTF_8));

            StringBuilder result = new StringBuilder();

            for (byte value : hash) {
                result.append(
                        String.format("%02x", value));
            }

            return result.toString();

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to generate record fingerprint.",
                    exception);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
