
package BhashaSahay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public class SchemeRequest {

    @NotBlank(message = "Scheme name is required")
    @Size(max = 200, message = "Scheme name cannot exceed 200 characters")
    private String name;

    @NotBlank(message = "Scheme description is required")
    private String description;

    @NotBlank(message = "Scheme category is required")
    private String category;

    @NotBlank(message = "Government authority is required")
    @Pattern(
            regexp = "CENTRAL|TELANGANA",
            message = "Authority must be CENTRAL or TELANGANA"
    )
    private String authority;

    private String benefits;

    private String eligibility;

    @NotEmpty(message = "At least one required document must be provided")
    private List<@NotBlank(message = "Document name cannot be blank") String>
            requiredDocuments;

    private String applicationProcess;

    @Size(max = 1000, message = "Website URL cannot exceed 1000 characters")
    private String officialWebsite;

    private String applicableState;

    private String department;

    private Boolean active = true;

    public SchemeRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getAuthority() {
        return authority;
    }

    public void setAuthority(String authority) {
        this.authority = authority;
    }

    public String getBenefits() {
        return benefits;
    }

    public void setBenefits(String benefits) {
        this.benefits = benefits;
    }

    public String getEligibility() {
        return eligibility;
    }

    public void setEligibility(String eligibility) {
        this.eligibility = eligibility;
    }

    public List<String> getRequiredDocuments() {
        return requiredDocuments;
    }

    public void setRequiredDocuments(List<String> requiredDocuments) {
        this.requiredDocuments = requiredDocuments;
    }

    public String getApplicationProcess() {
        return applicationProcess;
    }

    public void setApplicationProcess(String applicationProcess) {
        this.applicationProcess = applicationProcess;
    }

    public String getOfficialWebsite() {
        return officialWebsite;
    }

    public void setOfficialWebsite(String officialWebsite) {
        this.officialWebsite = officialWebsite;
    }

    public String getApplicableState() {
        return applicableState;
    }

    public void setApplicableState(String applicableState) {
        this.applicableState = applicableState;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
