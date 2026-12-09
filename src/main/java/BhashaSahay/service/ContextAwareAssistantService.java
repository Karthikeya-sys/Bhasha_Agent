
package BhashaSahay.service;

import BhashaSahay.dto.ContextAnalysisResponse;
import BhashaSahay.dto.ContextAwareAssistantResponse;
import BhashaSahay.dto.EligibilityCheckRequest;
import BhashaSahay.dto.EligibilityResult;
import BhashaSahay.dto.GovernmentServiceResponse;
import BhashaSahay.dto.SchemeAssistantResponse;
import BhashaSahay.entity.Scheme;
import BhashaSahay.entity.SchemeVerification;
import BhashaSahay.repository.SchemeRepository;
import BhashaSahay.repository.SchemeVerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContextAwareAssistantService {

    private final ContextExtractionService contextExtractionService;
    private final SchemeAssistantService schemeAssistantService;
    private final EligibilityService eligibilityService;
    private final SchemeRepository schemeRepository;
    private final SchemeVerificationRepository verificationRepository;
    private final GovernmentServiceManager governmentServiceManager;
    private final GeminiService geminiService;

    public ContextAwareAssistantService(
            ContextExtractionService contextExtractionService,
            SchemeAssistantService schemeAssistantService,
            EligibilityService eligibilityService,
            SchemeRepository schemeRepository,
            SchemeVerificationRepository verificationRepository,
            GovernmentServiceManager governmentServiceManager,
            GeminiService geminiService) {

        this.contextExtractionService = contextExtractionService;
        this.schemeAssistantService = schemeAssistantService;
        this.eligibilityService = eligibilityService;
        this.schemeRepository = schemeRepository;
        this.verificationRepository = verificationRepository;
        this.governmentServiceManager = governmentServiceManager;
        this.geminiService = geminiService;
    }

    public ContextAwareAssistantResponse processQuestion(String question) {

        ContextAnalysisResponse context =
                contextExtractionService.analyzeQuestion(question);

        String intent = context.getIntent() == null
                ? "GENERAL_ASSISTANCE"
                : context.getIntent().trim().toUpperCase();

        String answer;

        switch (intent) {

            case "SCHEME_DISCOVERY":
                answer = handleSchemeDiscovery(question);
                break;

            case "ELIGIBILITY_CHECK":
                answer = handleEligibilityCheck(context);
                break;

            case "SCHEME_INFORMATION":
                answer = handleSchemeInformation(context);
                break;

            case "GOVERNMENT_SERVICE":
                answer = handleGovernmentService(context);
                break;

            case "GENERAL_ASSISTANCE":
                answer = handleGeneralAssistance(question);
                break;

            default:
                answer = "I can help you understand government schemes "
                        + "and services. Could you please explain what "
                        + "assistance you are looking for?";
        }

        return new ContextAwareAssistantResponse(
                intent,
                context.getLanguage(),
                context,
                answer
        );
    }

    // ---------------------------------------------------------
    // 1. SCHEME DISCOVERY
    // ---------------------------------------------------------

    private String handleSchemeDiscovery(String question) {

        SchemeAssistantResponse response =
                schemeAssistantService.askQuestion(question);

        return response.getAnswer();
    }

    // ---------------------------------------------------------
    // 2. ELIGIBILITY CHECK
    // ---------------------------------------------------------

    private String handleEligibilityCheck(
            ContextAnalysisResponse context) {

        if (context.getState() == null
                || context.getState().isBlank()) {

            return "I can help you check which government schemes "
                    + "may be suitable for you. First, could you tell "
                    + "me which state you live in?";
        }

        Set<Long> verifiedSchemeIds = getVerifiedSchemeIds();

        if (verifiedSchemeIds.isEmpty()) {
            return "I can check your eligibility, but our database "
                    + "does not currently contain verified scheme "
                    + "information. I don't want to give you an "
                    + "incorrect result.";
        }

        EligibilityCheckRequest request =
                new EligibilityCheckRequest();

        request.setAge(context.getAge());
        request.setGender(context.getGender());
        request.setAnnualIncome(context.getAnnualIncome());
        request.setOccupation(context.getOccupation());
        request.setState(context.getState());
        request.setDistrict(context.getDistrict());

        List<EligibilityResult> allResults =
                eligibilityService.checkEligibility(request);

        // Only show results belonging to verified schemes.
        List<EligibilityResult> verifiedResults =
                allResults.stream()
                        .filter(result ->
                                verifiedSchemeIds.contains(result.getSchemeId()))
                        .toList();

        if (verifiedResults.isEmpty()) {
            return "I could not find a matching verified scheme "
                    + "in our current records. This does not necessarily "
                    + "mean that you are ineligible for government "
                    + "assistance. We may need more information or "
                    + "additional scheme records.";
        }

        StringBuilder resultContext = new StringBuilder();

        for (EligibilityResult result : verifiedResults) {

            resultContext.append("\nScheme: ")
                    .append(result.getSchemeName()).append("\n");

            resultContext.append("Authority: ")
                    .append(result.getAuthority()).append("\n");

            resultContext.append("Status: ")
                    .append(result.getStatus()).append("\n");

            resultContext.append("Benefits: ")
                    .append(result.getBenefits()).append("\n");

            resultContext.append("Matched conditions: ")
                    .append(result.getMatchedConditions()).append("\n");

            resultContext.append("Failed conditions: ")
                    .append(result.getFailedConditions()).append("\n");

            resultContext.append("Conditions requiring verification: ")
                    .append(result.getConditionsToVerify()).append("\n");
        }

        String prompt = """
                You are BhashaSahay, a friendly government assistance
                conversational assistant.

                Explain the eligibility assessment to the citizen.

                IMPORTANT RULES:

                1. Use only the supplied assessment results.
                2. Do not change any eligibility status.
                3. POTENTIAL_MATCH means potentially suitable, not
                   officially approved.
                4. NOT_ELIGIBLE means one or more recorded conditions
                   did not match. Explain the reason clearly.
                5. NEEDS_VERIFICATION means additional information
                   or official confirmation is required.
                6. Never guarantee that the citizen will receive a benefit.
                7. Explain missing information honestly.
                8. If more information is needed, ask a simple follow-up
                   question instead of assuming an answer.
                9. Use simple conversational language.
                10. Reply in the same language as the citizen whenever
                    possible.
                11. Do not expose internal technical terminology.

                CITIZEN'S QUESTION:
                """ + context.getQuestion() + """

                VERIFIED ELIGIBILITY RESULTS:
                """ + resultContext + """

                Explain the results naturally and suggest the next
                useful step for the citizen.
                """;

        return geminiService.askGemini(prompt);
    }

    // ---------------------------------------------------------
    // 3. SCHEME INFORMATION
    // ---------------------------------------------------------

    private String handleSchemeInformation(
            ContextAnalysisResponse context) {

        String requestedScheme = context.getRequestedScheme();

        if (requestedScheme == null || requestedScheme.isBlank()) {
            return "Which government scheme would you like to know "
                    + "about? You can tell me its name or describe "
                    + "the benefit you are looking for.";
        }

        Set<Long> verifiedSchemeIds = getVerifiedSchemeIds();

        List<Scheme> schemes =
                schemeRepository.findByNameContainingIgnoreCase(
                        requestedScheme
                );

        List<Scheme> verifiedSchemes = schemes.stream()
                .filter(Scheme::isActive)
                .filter(scheme ->
                        verifiedSchemeIds.contains(scheme.getId()))
                .toList();

        if (verifiedSchemes.isEmpty()) {
            return "I could not find a matching active and verified "
                    + "scheme in our records. You can describe the "
                    + "benefit you are looking for, and I can help "
                    + "you explore other available options.";
        }

        StringBuilder schemeContext = new StringBuilder();

        for (Scheme scheme : verifiedSchemes) {

            schemeContext.append("\nSCHEME: ")
                    .append(scheme.getName()).append("\n");

            schemeContext.append("Authority: ")
                    .append(scheme.getAuthority()).append("\n");

            schemeContext.append("Category: ")
                    .append(scheme.getCategory()).append("\n");

            schemeContext.append("Description: ")
                    .append(scheme.getDescription()).append("\n");

            schemeContext.append("Benefits: ")
                    .append(scheme.getBenefits()).append("\n");

            schemeContext.append("Eligibility: ")
                    .append(scheme.getEligibility()).append("\n");

            schemeContext.append("Documents: ")
                    .append(scheme.getRequiredDocuments()).append("\n");

            schemeContext.append("Application process: ")
                    .append(scheme.getApplicationProcess()).append("\n");

            schemeContext.append("Official website: ")
                    .append(scheme.getOfficialWebsite()).append("\n");
        }

        String prompt = """
                You are BhashaSahay, a friendly government assistance
                conversational assistant.

                Explain the requested government scheme directly
                to the citizen.

                RULES:

                1. Use only the supplied verified scheme information.
                2. Never invent benefits, eligibility, income limits,
                   age limits, required documents or procedures.
                3. Explain the application process in simple steps
                   when the information is available.
                4. Clearly identify information that is unavailable.
                5. Do not guarantee official eligibility or approval.
                6. If multiple matching schemes are supplied, explain
                   them separately.
                7. Reply in the citizen's language whenever possible.
                8. Use natural spoken language, not technical reports.
                9. Give a useful next step when possible.

                CITIZEN'S QUESTION:
                """ + context.getQuestion() + """

                VERIFIED SCHEME INFORMATION:
                """ + schemeContext + """

                Give a clear and helpful answer.
                """;

        return geminiService.askGemini(prompt);
    }

    // ---------------------------------------------------------
    // 4. GOVERNMENT SERVICES
    // ---------------------------------------------------------

    private String handleGovernmentService(
            ContextAnalysisResponse context) {

        String requestedService = context.getRequestedService();

        if (requestedService == null || requestedService.isBlank()) {
            return "I can help you with government services such as "
                    + "certificates, identity services and applications. "
                    + "Which service do you need help with?";
        }

        List<GovernmentServiceResponse> services =
                governmentServiceManager.search(requestedService);

        // Require a recorded source and verification date before
        // using service details as verified guidance.
        List<GovernmentServiceResponse> sourcedServices =
                services.stream()
                        .filter(service ->
                                "VERIFIED".equalsIgnoreCase(service.getVerificationStatus())
                                        && service.getSourceUrl() != null
                                        && !service.getSourceUrl().isBlank()
                                        && service.getLastVerifiedAt() != null
                        )
                        .toList();

        if (sourcedServices.isEmpty()) {
            return "I understand that you need help with "
                    + requestedService + ". However, I don't currently "
                    + "have sufficiently sourced information about this "
                    + "service. I don't want to give you incorrect "
                    + "application instructions. Please use the relevant "
                    + "official government portal or service centre "
                    + "for confirmation.";
        }

        StringBuilder serviceContext = new StringBuilder();

        for (GovernmentServiceResponse service : sourcedServices) {

            serviceContext.append("\nGOVERNMENT SERVICE: ")
                    .append(service.getName()).append("\n");

            serviceContext.append("Authority: ")
                    .append(service.getAuthority()).append("\n");

            serviceContext.append("Department: ")
                    .append(service.getDepartment()).append("\n");

            serviceContext.append("Description: ")
                    .append(service.getDescription()).append("\n");

            serviceContext.append("Eligibility: ")
                    .append(service.getEligibility()).append("\n");

            serviceContext.append("Required documents: ")
                    .append(service.getRequiredDocuments()).append("\n");

            serviceContext.append("Application process: ")
                    .append(service.getApplicationProcess()).append("\n");

            serviceContext.append("Official website: ")
                    .append(service.getOfficialWebsite()).append("\n");

            serviceContext.append("Source: ")
                    .append(service.getSourceUrl()).append("\n");

            serviceContext.append("Last recorded verification date: ")
                    .append(service.getLastVerifiedAt()).append("\n");
        }

        String prompt = """
                You are BhashaSahay, a friendly government services
                conversational assistant.

                Help the citizen understand how to access the requested
                government service.

                RULES:

                1. Use only the supplied service information.
                2. Explain the process in simple, numbered steps.
                3. Mention documents only when listed in the supplied data.
                4. Do not invent fees, deadlines, office addresses,
                   processing times or application links.
                5. If a detail is missing, say it needs confirmation.
                6. Do not claim that an application has been submitted.
                7. Explain the next useful action for the citizen.
                8. Reply in the citizen's language whenever possible.
                9. Use friendly and natural spoken language.
                10. Do not expose internal technical terminology.

                CITIZEN'S QUESTION:
                """ + context.getQuestion() + """

                GOVERNMENT SERVICE INFORMATION:
                """ + serviceContext + """

                Give the citizen a clear, practical answer.
                """;

        return geminiService.askGemini(prompt);
    }

    // ---------------------------------------------------------
    // 5. GENERAL ASSISTANCE
    // ---------------------------------------------------------

    private String handleGeneralAssistance(String question) {

        String prompt = """
                You are BhashaSahay, a friendly government assistance
                conversational assistant.

                Your main purpose is to help citizens understand
                government schemes and public services.

                RULES:

                1. Understand what the citizen is asking.
                2. Respond politely in simple, natural language.
                3. Reply in the same language as the citizen whenever
                   possible.
                4. You may answer general conversational questions.
                5. Do not invent current government schemes, benefits,
                   eligibility conditions, official procedures, fees
                   or application links.
                6. If the question requires government information
                   that is not available in verified records, explain
                   that limitation honestly.
                7. If the question is outside the platform's scope,
                   politely explain what BhashaSahay can help with.
                8. Do not expose internal technical terminology.

                CITIZEN'S QUESTION:
                """ + question + """

                Give a helpful, concise conversational response.
                """;

        return geminiService.askGemini(prompt);
    }

    // ---------------------------------------------------------
    // SHARED VERIFICATION HELPER
    // ---------------------------------------------------------

    private Set<Long> getVerifiedSchemeIds() {

        List<SchemeVerification> verifiedRecords =
                verificationRepository
                        .findByVerificationStatusIgnoreCase("VERIFIED");

        return verifiedRecords.stream()
                .map(SchemeVerification::getSchemeId)
                .collect(Collectors.toSet());
    }
}
