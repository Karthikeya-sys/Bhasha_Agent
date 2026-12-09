
package BhashaSahay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class GovernmentSourceRequest {

    @NotBlank(message = "Source name is required")
    @Size(max = 200)
    private String sourceName;

    @NotBlank(message = "Source type is required")
    @Pattern(
            regexp = "SCHEME_PORTAL|SERVICE_PORTAL|DEPARTMENT|OPEN_DATA|OTHER",
            message = "Invalid source type"
    )
    private String sourceType;

    @NotBlank(message = "Jurisdiction is required")
    @Pattern(
            regexp = "CENTRAL|TELANGANA|STATE|OTHER",
            message = "Invalid jurisdiction"
    )
    private String jurisdiction;

    private String department;

    @NotBlank(message = "Official URL is required")
    @Size(max = 1000)
    private String baseUrl;

    @Size(max = 1000)
    private String description;

    @Pattern(
            regexp = "MANUAL|API|CSV|JSON|RSS|WEB",
            message = "Invalid access method"
    )
    private String accessMethod = "MANUAL";

    @Pattern(
            regexp = "NEEDS_REVIEW|VERIFIED|OUTDATED",
            message = "Invalid verification status"
    )
    private String verificationStatus = "NEEDS_REVIEW";

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getJurisdiction() { return jurisdiction; }
    public void setJurisdiction(String jurisdiction) { this.jurisdiction = jurisdiction; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAccessMethod() { return accessMethod; }
    public void setAccessMethod(String accessMethod) { this.accessMethod = accessMethod; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}
