
package BhashaSahay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class GovernmentServiceRequest {

    @NotBlank
    @Size(max = 180)
    private String name;

    @NotBlank
    @Size(max = 80)
    private String category;

    @Pattern(regexp = "CENTRAL|TELANGANA", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String authority;

    @Size(max = 120)
    private String department;

    @NotBlank
    private String description;

    private String eligibility;
    private String requiredDocuments;
    private String applicationProcess;

    @Size(max = 1000)
    private String officialWebsite;

    @Size(max = 1000)
    private String sourceUrl;

    private LocalDate lastVerifiedAt;

    @Pattern(
            regexp = "VERIFIED|NEEDS_REVIEW|OUTDATED|DISCONTINUED",
            flags = Pattern.Flag.CASE_INSENSITIVE
    )
    private String verificationStatus;

    private String searchKeywords;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getAuthority() { return authority; }
    public void setAuthority(String authority) { this.authority = authority; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getEligibility() { return eligibility; }
    public void setEligibility(String eligibility) { this.eligibility = eligibility; }

    public String getRequiredDocuments() { return requiredDocuments; }
    public void setRequiredDocuments(String requiredDocuments) {
        this.requiredDocuments = requiredDocuments;
    }

    public String getApplicationProcess() { return applicationProcess; }
    public void setApplicationProcess(String applicationProcess) {
        this.applicationProcess = applicationProcess;
    }

    public String getOfficialWebsite() { return officialWebsite; }
    public void setOfficialWebsite(String officialWebsite) {
        this.officialWebsite = officialWebsite;
    }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public LocalDate getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(LocalDate lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getSearchKeywords() { return searchKeywords; }
    public void setSearchKeywords(String searchKeywords) {
        this.searchKeywords = searchKeywords;
    }
}
