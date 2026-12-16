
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

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContextAwareAssistantService {

    private static final String DETAILED_GOVERNMENT_RESPONSE_FORMAT = """
            For government schemes and services, provide a detailed, organised
            answer rather than a short summary. Use simple headings and numbered
            steps where useful. Include only relevant information supported by
            the supplied context: purpose, benefits, eligibility, documents,
            online/offline application process, where to apply, fees, deadlines,
            tracking, correction or grievance route, and official links. Clearly
            mark any unavailable detail as requiring confirmation from the
            responsible department. Do not invent facts or add empty sections.
            """;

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
            default:
                answer = handleGeneralAssistance(question);
                break;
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

        String question = context.getQuestion();

        if (context.getState() == null
                || context.getState().isBlank()) {

            return askGeminiFallback(
                    question,
                    "The citizen's state is missing. Explain generally "
                            + "how eligibility is determined and ask "
                            + "which state the citizen lives in. Do not "
                            + "make an eligibility decision."
            );
        }

        Set<Long> verifiedSchemeIds = getVerifiedSchemeIds();

        if (verifiedSchemeIds.isEmpty()) {

            return askGeminiFallback(
                    question,
                    "No verified scheme records are currently available "
                            + "for an eligibility assessment. Explain "
                            + "general possibilities without claiming "
                            + "that the citizen is eligible or ineligible."
            );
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

        List<EligibilityResult> verifiedResults =
                allResults.stream()
                        .filter(result ->
                                verifiedSchemeIds.contains(result.getSchemeId()))
                        .toList();

        if (verifiedResults.isEmpty()) {

            return askGeminiFallback(
                    question,
                    "No matching verified scheme was found in the local "
                            + "database. Explain that other government "
                            + "schemes may exist and that this is not "
                            + "an official eligibility decision."
            );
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

                Explain the supplied eligibility assessment.

                RULES:
                1. Use only the supplied assessment results.
                2. Never change an eligibility status.
                3. POTENTIAL_MATCH is not official approval.
                4. NOT_ELIGIBLE means recorded conditions did not match.
                5. NEEDS_VERIFICATION requires further confirmation.
                6. Never guarantee a government benefit.
                7. Explain missing information honestly.
                8. Ask a simple follow-up when necessary.
                9. Use simple conversational language.
                10. Reply in the citizen's language whenever possible.

                CITIZEN QUESTION:
                """ + question + """

                VERIFIED ELIGIBILITY RESULTS:
                """ + resultContext + """

                """ + DETAILED_GOVERNMENT_RESPONSE_FORMAT + """
                Explain the results and suggest the next useful step.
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

            return askGeminiFallback(
                    context.getQuestion(),
                    "The exact scheme name was not identified. Help the "
                            + "citizen understand the topic and ask for "
                            + "clarification only if necessary."
            );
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

            boolean matchingActiveSchemeExists = schemes.stream()
                    .anyMatch(Scheme::isActive);

            if (matchingActiveSchemeExists) {

                return schemeAssistantService
                        .askQuestion(context.getQuestion())
                        .getAnswer();
            }

            return askGeminiFallback(
                    context.getQuestion(),
                    "The requested scheme was not found in the local "
                            + "scheme catalogue. Provide general information "
                            + "if known, explain that current government "
                            + "details need official confirmation, and "
                            + "provide an appropriate official portal."
            );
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

                Explain the requested scheme using the supplied
                verified information.

                RULES:
                1. Never invent benefits or eligibility conditions.
                2. Never invent required documents or procedures.
                3. Explain unavailable details honestly.
                4. Do not guarantee approval.
                5. Explain the application process when available.
                6. Reply in the citizen's language.
                7. Use simple, natural conversational language.

                CITIZEN QUESTION:
                """ + context.getQuestion() + """

                VERIFIED SCHEME INFORMATION:
                """ + schemeContext + """

                """ + DETAILED_GOVERNMENT_RESPONSE_FORMAT + """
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

            return askGeminiFallback(
                    context.getQuestion(),
                    "The exact government service was not identified. "
                            + "Explain the general topic and ask for "
                            + "clarification if needed."
            );
        }

        List<GovernmentServiceResponse> services =
                governmentServiceManager.search(requestedService);

        List<GovernmentServiceResponse> sourcedServices =
                services.stream()
                        .filter(service ->
                                "VERIFIED".equalsIgnoreCase(
                                        service.getVerificationStatus())
                                        && service.getSourceUrl() != null
                                        && !service.getSourceUrl().isBlank()
                                        && service.getLastVerifiedAt() != null
                        )
                        .toList();

        if (sourcedServices.isEmpty()) {

            return askGeminiFallback(
                    context.getQuestion(),
                    "The requested service is not available in the "
                            + "local verified service database. Explain "
                            + "the general process if known, distinguish "
                            + "general guidance from confirmed rules, "
                            + "and provide a relevant official portal."
            );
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

            serviceContext.append("Last verification date: ")
                    .append(service.getLastVerifiedAt()).append("\n");
        }

        String prompt = """
                You are BhashaSahay, a friendly government services
                conversational assistant.

                Help the citizen understand the requested service.

                RULES:
                1. Use only the supplied verified service information
                   for exact government procedures.
                2. Explain the process in simple steps.
                3. Mention only supplied required documents.
                4. Never invent fees, deadlines or application links.
                5. Explain unavailable details honestly.
                6. Do not claim an application was submitted.
                7. Reply in the citizen's language.
                8. Use friendly conversational language.

                CITIZEN QUESTION:
                """ + context.getQuestion() + """

                VERIFIED GOVERNMENT SERVICE INFORMATION:
                """ + serviceContext + """

                """ + DETAILED_GOVERNMENT_RESPONSE_FORMAT + """
                Give the citizen a clear and practical answer.
                """;

        return geminiService.askGemini(prompt);
    }

    // ---------------------------------------------------------
    // 5. GENERAL ASSISTANCE AND GEMINI FALLBACK
    // ---------------------------------------------------------

    private String handleGeneralAssistance(String question) {

        return askGeminiFallback(
                question,
                "No special database information is required. "
                        + "Answer the user's question directly."
        );
    }

    private String askGeminiFallback(
            String question,
            String additionalContext) {

        String prompt = """
                You are BhashaSahay, a helpful, friendly and
                multilingual conversational AI assistant.

                Your primary focus is helping citizens understand
                government schemes, public services and useful
                information. However, you are NOT restricted to
                government-related questions.

                You can answer general questions about education,
                technology, science, daily life, banking concepts,
                travel, language, mathematics and other ordinary topics.

                DATABASE CONTEXT:
                """ + additionalContext + """

                IMPORTANT RESPONSE RULES:

                1. Try to answer the user's actual question helpfully.
                2. Do not reply that you cannot help simply because
                   information is absent from the local database.
                3. Use your general knowledge for basic explanations.
                4. Never pretend that general AI knowledge is verified
                   or live government information.
                5. For government schemes and services, distinguish
                   general explanations from current official rules.
                6. Never invent scheme benefits, eligibility limits,
                   application deadlines, fees, documents or procedures.
                7. If exact current government information is unavailable,
                   explain what needs official confirmation.
                8. When relevant, provide a useful official government
                   website link. Prefer these known official portals:

                   Central schemes:
                   https://www.myscheme.gov.in/
                   https://www.india.gov.in/

                   Telangana:
                   https://www.telangana.gov.in/

                   Aadhaar:
                   https://uidai.gov.in/

                   Ayushman Bharat:
                   https://nha.gov.in/

                9. Only provide a portal link when relevant. Do not
                   invent deep links or claim that you checked a portal.
                10. If live or latest information is requested, clearly
                    say when you cannot verify it in real time.
                11. Reply in the same language as the user whenever
                    possible.
                12. Use simple language that an ordinary citizen
                    can understand.
                13. Do not expose internal database, API or routing
                    implementation details.
                14. Do not force unrelated questions into government
                    topics.
                15. For government schemes and services, provide the relevant
                    detailed guidance using headings and numbered steps; do not
                    reduce an application process to a short summary.

                USER QUESTION:
                """ + question + """

                """ + DETAILED_GOVERNMENT_RESPONSE_FORMAT + """
                Provide a natural, direct and helpful answer.
                """;

        return geminiService.askGemini(prompt);
    }

    // ---------------------------------------------------------
    // 6. HELPER METHODS
    // ---------------------------------------------------------

    private boolean indicatesNoDatabaseMatch(String answer) {

        if (answer == null) {
            return true;
        }

        String normalized = answer.toLowerCase();

        return normalized.contains("no matching scheme")
                || normalized.contains("no schemes found")
                || normalized.contains("no relevant schemes")
                || normalized.contains("no scheme is available")
                || normalized.contains("not found in our database")
                || normalized.contains("no verified scheme");
    }

    private Set<Long> getVerifiedSchemeIds() {

        List<SchemeVerification> verifiedRecords =
                verificationRepository
                        .findByVerificationStatusIgnoreCase("VERIFIED");

        return verifiedRecords.stream()
                .map(SchemeVerification::getSchemeId)
                .collect(Collectors.toSet());
    }
}
