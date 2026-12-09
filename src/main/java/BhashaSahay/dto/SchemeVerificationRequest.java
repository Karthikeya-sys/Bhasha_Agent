
package BhashaSahay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class SchemeVerificationRequest {

    @NotBlank
    @Pattern(
            regexp = "VERIFIED|NEEDS_REVIEW|OUTDATED|DISCONTINUED",
            message = "Invalid verification status"
    )
    private String verificationStatus;

    @Size(max = 1000)
    private String sourceUrl;

    @Size(max = 180)
    private String sourceName;

    @Size(max = 1000)
    private String applicationUrl;

    private String verificationNotes;

    private LocalDate lastVerifiedAt;

    public SchemeVerificationRequest() {
    }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getApplicationUrl() { return applicationUrl; }
    public void setApplicationUrl(String applicationUrl) {
        this.applicationUrl = applicationUrl;
    }

    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) {
        this.verificationNotes = verificationNotes;
    }

    public LocalDate getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(LocalDate lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }
}
