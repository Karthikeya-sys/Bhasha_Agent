
package BhashaSahay.service;

import BhashaSahay.dto.EligibilityCheckRequest;
import BhashaSahay.dto.EligibilityResult;
import BhashaSahay.entity.Scheme;
import BhashaSahay.repository.SchemeRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EligibilityService {

    private final SchemeRepository schemeRepository;

    public EligibilityService(SchemeRepository schemeRepository) {
        this.schemeRepository = schemeRepository;
    }

    public List<EligibilityResult> checkEligibility(
            EligibilityCheckRequest request) {

        List<Scheme> schemes = schemeRepository.findByActiveTrue();
        List<EligibilityResult> results = new ArrayList<>();

        for (Scheme scheme : schemes) {
            results.add(checkSingleScheme(scheme, request));
        }

        return results;
    }

    private EligibilityResult checkSingleScheme(
            Scheme scheme,
            EligibilityCheckRequest request) {

        List<String> matched = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        List<String> verify = new ArrayList<>();

        String eligibility = scheme.getEligibility() == null
                ? ""
                : scheme.getEligibility().toLowerCase();

        // Check applicable state
        String applicableState = scheme.getApplicableState();

        if (applicableState != null
                && !applicableState.isBlank()
                && !applicableState.equalsIgnoreCase("All India")
                && !applicableState.equalsIgnoreCase("India")
                && !applicableState.equalsIgnoreCase("National")) {

            if (applicableState.equalsIgnoreCase(request.getState())) {
                matched.add("Your state matches the scheme's applicable state.");
            } else {
                failed.add("This scheme is listed for "
                        + applicableState + ", not " + request.getState() + ".");
            }
        }

        // Check minimum age when explicitly stated
        Pattern minimumAgePattern = Pattern.compile(
                "(?:minimum age|at least|above|over)\\s*(?:of\\s*)?(\\d{1,3})"
        );

        Matcher minMatcher = minimumAgePattern.matcher(eligibility);

        if (minMatcher.find()) {
            int minimumAge = Integer.parseInt(minMatcher.group(1));

            if (request.getAge() == null) {
                verify.add("User's age is required. Minimum age: "
                        + minimumAge + ".");
            } else if (request.getAge() >= minimumAge) {
                matched.add("Age meets the stated minimum of "
                        + minimumAge + " years.");
            } else {
                failed.add("Minimum required age is "
                        + minimumAge + " years.");
            }
        }

        // Check maximum age when explicitly stated
        Pattern maximumAgePattern = Pattern.compile(
                "(?:maximum age|up to|below|under|not more than)\\s*(?:of\\s*)?(\\d{1,3})"
        );

        Matcher maxMatcher = maximumAgePattern.matcher(eligibility);

        if (maxMatcher.find()) {
            int maximumAge = Integer.parseInt(maxMatcher.group(1));

            if (request.getAge() == null) {
                verify.add("User's age is required. Maximum age: "
                        + maximumAge + ".");
            } else if (request.getAge() <= maximumAge) {
                matched.add("Age is within the stated maximum of "
                        + maximumAge + " years.");
            } else {
                failed.add("Maximum permitted age is "
                        + maximumAge + " years.");
            }
        }

        // Check an explicitly stated annual/family income ceiling
        Pattern incomePattern = Pattern.compile(
                "(?:(?:annual|family|household)\\s+)?income"
                        + ".{0,50}?(?:less than|below|not exceed(?:ing)?|up to|maximum(?: of)?)"
                        + "\\s*(?:rs\\.?|₹|inr)?\\s*([\\d,]+)"
        );

        Matcher incomeMatcher = incomePattern.matcher(eligibility);

        if (incomeMatcher.find()) {
            BigDecimal maximumIncome = new BigDecimal(
                    incomeMatcher.group(1).replace(",", "")
            );

            if (request.getAnnualIncome() == null) {
                verify.add("Annual income is required to check the scheme's income limit.");
            } else if (request.getAnnualIncome().compareTo(maximumIncome) <= 0) {
                matched.add("Annual income is within the stated limit.");
            } else {
                failed.add("Annual income exceeds the stated limit of "
                        + maximumIncome.toPlainString() + ".");
            }
        }

        // Check explicit women-only conditions
        boolean womenOnly = eligibility.contains("women only")
                || eligibility.contains("female applicants only")
                || eligibility.contains("only for women");

        if (womenOnly) {
            if (request.getGender() == null || request.getGender().isBlank()) {
                verify.add("Gender is required to verify this scheme's condition.");
            } else if (request.getGender().equalsIgnoreCase("female")
                    || request.getGender().equalsIgnoreCase("woman")) {
                matched.add("Gender matches the stated women-only condition.");
            } else {
                failed.add("This scheme's description specifies women applicants only.");
            }
        }

        // Do not assume that unrecognized eligibility text has been satisfied
        if (matched.isEmpty() && failed.isEmpty() && verify.isEmpty()) {
            verify.add("The scheme's eligibility description requires further review.");
        } else {
            verify.add("Review the complete official eligibility conditions before applying.");
        }

        String status;

        if (!failed.isEmpty()) {
            status = "NOT_ELIGIBLE";
        } else if (matched.isEmpty()) {
            status = "NEEDS_VERIFICATION";
        } else {
            status = "POTENTIAL_MATCH";
        }

        return new EligibilityResult(
                scheme.getId(),
                scheme.getName(),
                scheme.getAuthority(),
                scheme.getCategory(),
                scheme.getBenefits(),
                scheme.getOfficialWebsite(),
                status,
                matched,
                failed,
                verify,
                "This is an initial automated assessment, not an official eligibility decision."
        );
    }
}
