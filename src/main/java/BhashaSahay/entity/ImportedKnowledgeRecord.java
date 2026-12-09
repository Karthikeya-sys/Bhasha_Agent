
package BhashaSahay.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "imported_knowledge_records",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_imported_knowledge_fingerprint",
                        columnNames = "fingerprint"
                )
        }
)
public class ImportedKnowledgeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long importJobId;

    @Column(nullable = false)
    private Long sourceId;

    @Column(nullable = false, length = 30)
    private String recordType = "UNKNOWN";

    @Column(nullable = false, length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 200)
    private String category;

    @Column(length = 200)
    private String authority;

    @Column(length = 50)
    private String jurisdiction;

    @Column(length = 1500)
    private String officialUrl;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(nullable = false, length = 30)
    private String reviewStatus = "PENDING_REVIEW";

    @Column(columnDefinition = "TEXT")
    private String rawData;

    private LocalDateTime extractedAt;

    @PrePersist
    protected void onCreate() {
        if (extractedAt == null) {
            extractedAt = LocalDateTime.now();
        }

        if (reviewStatus == null) {
            reviewStatus = "PENDING_REVIEW";
        }

        if (recordType == null) {
            recordType = "UNKNOWN";
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getImportJobId() { return importJobId; }
    public void setImportJobId(Long importJobId) {
        this.importJobId = importJobId;
    }

    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }

    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) {
        this.recordType = recordType;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) {
        this.category = category;
    }

    public String getAuthority() { return authority; }
    public void setAuthority(String authority) {
        this.authority = authority;
    }

    public String getJurisdiction() { return jurisdiction; }
    public void setJurisdiction(String jurisdiction) {
        this.jurisdiction = jurisdiction;
    }

    public String getOfficialUrl() { return officialUrl; }
    public void setOfficialUrl(String officialUrl) {
        this.officialUrl = officialUrl;
    }

    public String getFingerprint() { return fingerprint; }
    public void setFingerprint(String fingerprint) {
        this.fingerprint = fingerprint;
    }

    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getRawData() { return rawData; }
    public void setRawData(String rawData) {
        this.rawData = rawData;
    }

    public LocalDateTime getExtractedAt() { return extractedAt; }
    public void setExtractedAt(LocalDateTime extractedAt) {
        this.extractedAt = extractedAt;
    }
}
