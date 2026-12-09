
package BhashaSahay.dto;

import java.util.List;

public class EligibilityResult {

    private Long schemeId;
    private String schemeName;
    private String authority;
    private String category;
    private String benefits;
    private String officialWebsite;
    private String status;
    private List<String> matchedConditions;
    private List<String> failedConditions;
    private List<String> conditionsToVerify;
    private String verificationNote;

    public EligibilityResult(
            Long schemeId,
            String schemeName,
            String authority,
            String category,
            String benefits,
            String officialWebsite,
            String status,
            List<String> matchedConditions,
            List<String> failedConditions,
            List<String> conditionsToVerify,
            String verificationNote) {

        this.schemeId = schemeId;
        this.schemeName = schemeName;
        this.authority = authority;
        this.category = category;
        this.benefits = benefits;
        this.officialWebsite = officialWebsite;
        this.status = status;
        this.matchedConditions = matchedConditions;
        this.failedConditions = failedConditions;
        this.conditionsToVerify = conditionsToVerify;
        this.verificationNote = verificationNote;
    }

    public Long getSchemeId() { return schemeId; }
    public String getSchemeName() { return schemeName; }
    public String getAuthority() { return authority; }
    public String getCategory() { return category; }
    public String getBenefits() { return benefits; }
    public String getOfficialWebsite() { return officialWebsite; }
    public String getStatus() { return status; }
    public List<String> getMatchedConditions() { return matchedConditions; }
    public List<String> getFailedConditions() { return failedConditions; }
    public List<String> getConditionsToVerify() { return conditionsToVerify; }
    public String getVerificationNote() { return verificationNote; }
}
