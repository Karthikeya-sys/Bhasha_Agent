
package BhashaSahay.service;

import BhashaSahay.dto.ContextAnalysisResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ContextExtractionService {

    private static final Map<String, String> SCHEME_NAMES =
            new LinkedHashMap<>();

    private static final Map<String, String> SERVICE_NAMES =
            new LinkedHashMap<>();

    static {
        // Common scheme names and aliases
        SCHEME_NAMES.put("pm kisan", "PM-KISAN");
        SCHEME_NAMES.put("pm-kisan", "PM-KISAN");
        SCHEME_NAMES.put("pradhan mantri kisan samman nidhi",
                "PM-KISAN");
        SCHEME_NAMES.put("pm kisan samman nidhi", "PM-KISAN");

        SCHEME_NAMES.put("aasara", "Aasara Pension");
        SCHEME_NAMES.put("ఆసరా", "Aasara Pension");
        SCHEME_NAMES.put("आसरा", "Aasara Pension");

        SCHEME_NAMES.put("ayushman bharat", "Ayushman Bharat");
        SCHEME_NAMES.put("ఆయుష్మాన్ భారత్", "Ayushman Bharat");
        SCHEME_NAMES.put("आयुष्मान भारत", "Ayushman Bharat");

        SCHEME_NAMES.put("rythu bandhu", "Rythu Bandhu");
        SCHEME_NAMES.put("రైతు బంధు", "Rythu Bandhu");

        SCHEME_NAMES.put("pmay", "Pradhan Mantri Awas Yojana");
        SCHEME_NAMES.put("pm awas yojana",
                "Pradhan Mantri Awas Yojana");
        SCHEME_NAMES.put("pradhan mantri awas yojana",
                "Pradhan Mantri Awas Yojana");

        SCHEME_NAMES.put("atal pension", "Atal Pension Yojana");
        SCHEME_NAMES.put("atal pension yojana",
                "Atal Pension Yojana");

        // Common government services
        SERVICE_NAMES.put("voter id", "Voter ID services");
        SERVICE_NAMES.put("voter card", "Voter ID services");
        SERVICE_NAMES.put("ఎన్నికల గుర్తింపు", "Voter ID services");
        SERVICE_NAMES.put("ఓటరు", "Voter ID services");
        SERVICE_NAMES.put("वोटर आईडी", "Voter ID services");
        SERVICE_NAMES.put("मतदाता पहचान", "Voter ID services");

        SERVICE_NAMES.put("aadhaar", "Aadhaar services");
        SERVICE_NAMES.put("aadhar", "Aadhaar services");
        SERVICE_NAMES.put("ఆధార్", "Aadhaar services");
        SERVICE_NAMES.put("आधार", "Aadhaar services");

        SERVICE_NAMES.put("ration card", "Ration card services");
        SERVICE_NAMES.put("రేషన్ కార్డు", "Ration card services");
        SERVICE_NAMES.put("राशन कार्ड", "Ration card services");

        SERVICE_NAMES.put("birth certificate", "Birth certificate");
        SERVICE_NAMES.put("జనన ధృవీకరణ", "Birth certificate");
        SERVICE_NAMES.put("जन्म प्रमाण पत्र", "Birth certificate");

        SERVICE_NAMES.put("death certificate", "Death certificate");
        SERVICE_NAMES.put("మరణ ధృవీకరణ", "Death certificate");
        SERVICE_NAMES.put("मृत्यु प्रमाण पत्र", "Death certificate");

        SERVICE_NAMES.put("income certificate", "Income certificate");
        SERVICE_NAMES.put("ఆదాయ ధృవీకరణ", "Income certificate");
        SERVICE_NAMES.put("आय प्रमाण पत्र", "Income certificate");

        SERVICE_NAMES.put("caste certificate", "Caste certificate");
        SERVICE_NAMES.put("కుల ధృవీకరణ", "Caste certificate");
        SERVICE_NAMES.put("जाति प्रमाण पत्र", "Caste certificate");

        SERVICE_NAMES.put("passport", "Passport services");
        SERVICE_NAMES.put("పాస్‌పోర్ట్", "Passport services");
        SERVICE_NAMES.put("पासपोर्ट", "Passport services");

        SERVICE_NAMES.put("driving licence", "Driving licence");
        SERVICE_NAMES.put("driving license", "Driving licence");
        SERVICE_NAMES.put("డ్రైవింగ్ లైసెన్స్", "Driving licence");
        SERVICE_NAMES.put("ड्राइविंग लाइसेंस", "Driving licence");
    }

    public ContextAnalysisResponse analyzeQuestion(String question) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "The question cannot be empty."
            );
        }

        String normalized = question.toLowerCase(Locale.ROOT);

        ContextAnalysisResponse result =
                new ContextAnalysisResponse();

        result.setQuestion(question);
        result.setLanguage(detectLanguage(question));

        result.setAge(extractAge(normalized));
        result.setGender(extractGender(normalized));
        result.setAnnualIncome(extractAnnualIncome(normalized));
        result.setOccupation(extractOccupation(normalized));

        result.setState(extractState(normalized));
        result.setDistrict(extractDistrict(normalized));

        String requestedScheme = findMatch(normalized, SCHEME_NAMES);
        String requestedService = findMatch(normalized, SERVICE_NAMES);

        result.setRequestedScheme(requestedScheme);
        result.setRequestedService(requestedService);

        String intent = classifyIntent(
                normalized,
                requestedScheme,
                requestedService
        );

        result.setIntent(intent);

        List<String> missingInformation = new ArrayList<>();

        if ("ELIGIBILITY_CHECK".equals(intent)) {

            if (result.getState() == null) {
                missingInformation.add("State");
            }

            if (result.getAge() == null) {
                missingInformation.add("Age");
            }

            if (result.getOccupation() == null) {
                missingInformation.add("Occupation");
            }
        }

        result.setMissingInformation(missingInformation);

        return result;
    }

    // ---------------------------------------------------------
    // LANGUAGE DETECTION
    // ---------------------------------------------------------

    private String detectLanguage(String question) {

        int teluguCount = 0;
        int hindiCount = 0;

        for (int i = 0; i < question.length();) {

            int codePoint = question.codePointAt(i);

            if (codePoint >= 0x0C00 && codePoint <= 0x0C7F) {
                teluguCount++;
            }

            if (codePoint >= 0x0900 && codePoint <= 0x097F) {
                hindiCount++;
            }

            i += Character.charCount(codePoint);
        }

        if (teluguCount > hindiCount && teluguCount > 0) {
            return "Telugu";
        }

        if (hindiCount > teluguCount && hindiCount > 0) {
            return "Hindi";
        }

        return "English";
    }

    // ---------------------------------------------------------
    // INTENT CLASSIFICATION
    // ---------------------------------------------------------

    private String classifyIntent(
            String question,
            String requestedScheme,
            String requestedService) {

        if (containsAny(question,
                "eligible", "eligibility", "qualify",
                "do i qualify", "am i eligible",
                "can i get", "check my eligibility",
                "అర్హత", "అర్హుడ", "అర్హురాల",
                "అర్హత ఉందా", "పొందగలనా",
                "पात्र", "पात्रता", "योग्य",
                "क्या मुझे मिल सकता", "क्या मैं पात्र")) {

            return "ELIGIBILITY_CHECK";
        }

        if (requestedService != null) {
            return "GOVERNMENT_SERVICE";
        }

        if (requestedScheme != null) {
            return "SCHEME_INFORMATION";
        }

        boolean schemeTopic = containsAny(question,
                "scheme", "schemes", "yojana", "pension",
                "government benefit", "government assistance",
                "welfare scheme", "subsidy",
                "పథకం", "పథకాలు", "ప్రభుత్వ పథకం",
                "పెన్షన్", "ప్రభుత్వ సహాయం",
                "योजना", "सरकारी योजना", "पेंशन",
                "सरकारी सहायता", "सब्सिडी");

        if (schemeTopic && containsAny(question,
                "about", "details", "information", "explain",
                "tell me", "what is", "ఏమిటి", "వివరాలు",
                "గురించి", "చెప్పండి",
                "क्या है", "जानकारी", "बताइए", "विवरण")) {

            return "SCHEME_INFORMATION";
        }

        if (schemeTopic) {
            return "SCHEME_DISCOVERY";
        }

        return "GENERAL_ASSISTANCE";
    }

    // ---------------------------------------------------------
    // PERSONAL DETAIL EXTRACTION
    // ---------------------------------------------------------

    private Integer extractAge(String question) {

        Pattern[] patterns = {
                Pattern.compile(
                        "(?:age|aged|వయసు|వయస్సు|उम्र|आयु)"
                                + "\\s*(?:is|:)?\\s*(\\d{1,3})"
                ),
                Pattern.compile(
                        "(?:i am|i'm|నా వయసు|मेरी उम्र)"
                                + "\\s*(\\d{1,3})"
                ),
                Pattern.compile(
                        "(\\d{1,3})\\s*(?:years old|సంవత్సరాలు|సంవత్సరాల|साल|वर्ष)"
                )
        };

        for (Pattern pattern : patterns) {

            Matcher matcher = pattern.matcher(question);

            if (matcher.find()) {

                try {
                    int age = Integer.parseInt(matcher.group(1));

                    if (age >= 0 && age <= 120) {
                        return age;
                    }
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }

        return null;
    }

    private String extractGender(String question) {

        if (containsAny(question,
                "female", "woman", "girl", "స్త్రీ", "మహిళ",
                "ఆడ", "महिला", "स्त्री")) {
            return "Female";
        }

        if (containsAny(question,
                "male", "man", "boy", "పురుషుడు", "మగ",
                "पुरुष", "आदमी")) {
            return "Male";
        }

        if (containsAny(question,
                "transgender", "ట్రాన్స్‌జెండర్",
                "ట్రాన్స్ జెండర్", "किन्नर", "ट्रांसजेंडर")) {
            return "Transgender";
        }

        return null;
    }

    private BigDecimal extractAnnualIncome(String question) {

        Pattern pattern = Pattern.compile(
                "(?:annual income|yearly income|income|"
                        + "సంవత్సర ఆదాయం|వార్షిక ఆదాయం|ఆదాయం|"
                        + "वार्षिक आय|सालाना आय|आय)"
                        + "\\s*(?:is|of|:|=|₹|rs\\.?|రూ\\.?)*\\s*"
                        + "([0-9][0-9,]*)"
        );

        Matcher matcher = pattern.matcher(question);

        if (!matcher.find()) {
            return null;
        }

        try {
            return new BigDecimal(
                    matcher.group(1).replace(",", "")
            );
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String extractOccupation(String question) {

        if (containsAny(question,
                "farmer", "agriculture", "వ్యవసాయదారుడు",
                "రైతు", "किसान", "खेती")) {
            return "Farmer";
        }

        if (containsAny(question,
                "student", "విద్యార్థి", "విద్యార్థిని",
                "छात्र", "छात्रा", "विद्यार्थी")) {
            return "Student";
        }

        if (containsAny(question,
                "unemployed", "jobless", "నిరుద్యోగి",
                "बेरोजगार")) {
            return "Unemployed";
        }

        if (containsAny(question,
                "private employee", "ప్రైవేట్ ఉద్యోగి",
                "निजी कर्मचारी")) {
            return "Private Employee";
        }

        if (containsAny(question,
                "government employee", "ప్రభుత్వ ఉద్యోగి",
                "सरकारी कर्मचारी")) {
            return "Government Employee";
        }

        if (containsAny(question,
                "self employed", "self-employed",
                "స్వయం ఉపాధి", "स्वरोजगार")) {
            return "Self-employed";
        }

        return null;
    }

    // ---------------------------------------------------------
    // LOCATION EXTRACTION
    // ---------------------------------------------------------

    private String extractState(String question) {

        if (containsAny(question, "telangana", "తెలంగాణ", "तेलंगाना")) {
            return "Telangana";
        }

        if (containsAny(question,
                "andhra pradesh", "ఆంధ్రప్రదేశ్", "आंध्र प्रदेश")) {
            return "Andhra Pradesh";
        }

        if (containsAny(question, "karnataka", "కర్ణాటక", "कर्नाटक")) {
            return "Karnataka";
        }

        if (containsAny(question, "tamil nadu", "తమిళనాడు", "तमिलनाडु")) {
            return "Tamil Nadu";
        }

        if (containsAny(question, "kerala", "కేరళ", "केरल")) {
            return "Kerala";
        }

        if (containsAny(question, "maharashtra", "మహారాష్ట్ర", "महाराष्ट्र")) {
            return "Maharashtra";
        }

        if (containsAny(question, "uttar pradesh", "उत्तर प्रदेश")) {
            return "Uttar Pradesh";
        }

        if (containsAny(question, "madhya pradesh", "मध्य प्रदेश")) {
            return "Madhya Pradesh";
        }

        if (containsAny(question, "rajasthan", "राजस्थान")) {
            return "Rajasthan";
        }

        if (containsAny(question, "gujarat", "గుజరాత్", "गुजरात")) {
            return "Gujarat";
        }

        if (containsAny(question, "west bengal", "पश्चिम बंगाल")) {
            return "West Bengal";
        }

        if (containsAny(question, "bihar", "బీహార్", "बिहार")) {
            return "Bihar";
        }

        if (containsAny(question, "odisha", "ఒడిశా", "ओडिशा")) {
            return "Odisha";
        }

        if (containsAny(question, "punjab", "పంజాబ్", "पंजाब")) {
            return "Punjab";
        }

        if (containsAny(question, "haryana", "హర్యానా", "हरियाणा")) {
            return "Haryana";
        }

        return null;
    }

    private String extractDistrict(String question) {

        String[] districts = {
                "Hyderabad", "Medchal-Malkajgiri", "Rangareddy",
                "Ranga Reddy", "Hanumakonda", "Warangal",
                "Karimnagar", "Nizamabad", "Khammam",
                "Nalgonda", "Siddipet", "Suryapet",
                "Mahabubnagar", "Adilabad", "Jagtial",
                "Mancherial", "Sangareddy", "Vikarabad",
                "Kamareddy", "Jangaon", "Bhadradri Kothagudem",
                "Peddapalli", "Rajanna Sircilla",
                "Yadadri Bhuvanagiri", "Narayanpet",
                "Jogulamba Gadwal", "Nagarkurnool",
                "Mulugu", "Jayashankar Bhupalpally",
                "Kumuram Bheem Asifabad"
        };

        for (String district : districts) {

            if (question.contains(district.toLowerCase(Locale.ROOT))) {
                return district;
            }
        }

        return null;
    }

    // ---------------------------------------------------------
    // COMMON HELPERS
    // ---------------------------------------------------------

    private String findMatch(
            String question,
            Map<String, String> candidates) {

        for (Map.Entry<String, String> entry : candidates.entrySet()) {

            if (question.contains(entry.getKey().toLowerCase(Locale.ROOT))) {
                return entry.getValue();
            }
        }

        return null;
    }

    private boolean containsAny(
            String question,
            String... keywords) {

        for (String keyword : keywords) {

            if (question.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        return false;
    }
}
