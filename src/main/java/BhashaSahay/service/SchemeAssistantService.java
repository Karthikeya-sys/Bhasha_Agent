
package BhashaSahay.service;

import BhashaSahay.dto.SchemeAssistantResponse;
import BhashaSahay.entity.Scheme;
import BhashaSahay.entity.SchemeVerification;
import BhashaSahay.repository.SchemeRepository;
import BhashaSahay.repository.SchemeVerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SchemeAssistantService {

    private final SchemeRepository schemeRepository;
    private final SchemeVerificationRepository verificationRepository;
    private final GeminiService geminiService;

    public SchemeAssistantService(
            SchemeRepository schemeRepository,
            SchemeVerificationRepository verificationRepository,
            GeminiService geminiService) {

        this.schemeRepository = schemeRepository;
        this.verificationRepository = verificationRepository;
        this.geminiService = geminiService;
    }

    @Transactional(readOnly = true)
    public SchemeAssistantResponse askQuestion(String question) {

        // Get only records marked as verified.
        List<SchemeVerification> verifiedRecords =
                verificationRepository
                        .findByVerificationStatusIgnoreCase("VERIFIED");

        if (verifiedRecords.isEmpty()) {
            return new SchemeAssistantResponse(
                    question,
                    "I can help you find government schemes. However, " +
                            "there are currently no verified scheme records available " +
                            "in our database. I don't want to give you incorrect " +
                            "government information. Please try again after the " +
                            "scheme information has been verified.",
                    0
            );
        }

        // Build a map connecting scheme IDs with their verification records.
        Map<Long, SchemeVerification> verificationMap =
                verifiedRecords.stream().collect(
                        Collectors.toMap(
                                SchemeVerification::getSchemeId,
                                verification -> verification,
                                (first, second) -> first
                        )
                );

        Set<Long> verifiedSchemeIds = verificationMap.keySet();

        // Retrieve active schemes that also have VERIFIED records.
        List<Scheme> schemes = schemeRepository.findByActiveTrue()
                .stream()
                .filter(scheme -> verifiedSchemeIds.contains(scheme.getId()))
                .toList();

        if (schemes.isEmpty()) {
            return new SchemeAssistantResponse(
                    question,
                    "I could not find any active and verified government " +
                            "schemes at the moment. I don't want to provide outdated " +
                            "or unconfirmed information.",
                    0
            );
        }

        // Prepare verified scheme information for Gemini.
        StringBuilder schemeContext = new StringBuilder();

        for (Scheme scheme : schemes) {

            SchemeVerification verification =
                    verificationMap.get(scheme.getId());

            schemeContext.append("\n\n================================\n");
            schemeContext.append("VERIFIED GOVERNMENT SCHEME\n");
            schemeContext.append("================================\n");

            schemeContext.append("Scheme name: ")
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

            schemeContext.append("Applicable state: ")
                    .append(scheme.getApplicableState()).append("\n");

            schemeContext.append("Required documents: ")
                    .append(scheme.getRequiredDocuments()).append("\n");

            schemeContext.append("Application process: ")
                    .append(scheme.getApplicationProcess()).append("\n");

            schemeContext.append("Official website: ")
                    .append(scheme.getOfficialWebsite()).append("\n");

            schemeContext.append("Official application URL: ")
                    .append(verification.getApplicationUrl()).append("\n");

            schemeContext.append("Information source: ")
                    .append(verification.getSourceUrl()).append("\n");

            schemeContext.append("Last verified date: ")
                    .append(verification.getLastVerifiedAt()).append("\n");

            schemeContext.append("Verification notes: ")
                    .append(verification.getVerificationNotes()).append("\n");
        }

        String prompt = """
                You are BhashaSahay, a friendly, reliable and conversational
                government assistance voice assistant.

                Your purpose is to help citizens understand government schemes
                and access government services.

                The user may ask about any subject covered by the supplied
                government information. Do not focus on only one category.

                RESPONSE RULES:

                1. Understand the actual question before answering.

                2. Respond naturally, as if you are speaking directly to
                   the citizen. Do not sound like a database or a technical
                   report.

                3. Use simple, everyday language that ordinary citizens
                   can understand.

                4. Reply in the same language as the user whenever possible,
                   including Telugu, Hindi and English.

                5. Use only the supplied verified scheme information for
                   scheme-specific facts.

                6. Never invent scheme names, benefits, eligibility criteria,
                   income limits, age limits, document requirements,
                   application fees, deadlines or application links.

                7. Never guarantee that a person is officially eligible.
                   Explain when eligibility needs to be confirmed by the
                   responsible government department.

                8. When explaining an application process, provide the
                   available steps in the correct order. Do not invent
                   missing steps.

                9. When explaining documents, clearly distinguish between
                   confirmed required documents and information that is
                   unavailable.

                10. When multiple relevant schemes exist, explain the
                    relevant options separately and help the user understand
                    their differences.

                11. If the user gives personal details, use only those details
                    that are relevant to the question. Do not assume missing
                    information.

                12. If the user asks a follow-up question, answer it in
                    the context of the conversation when that context
                    is available.

                13. If the supplied information does not contain the answer,
                    say so clearly and guide the user towards the official
                    source when one is provided.

                14. Do not claim that you submitted an application, contacted
                    an office or checked a live government portal.

                15. Avoid unnecessarily long answers. Explain one step at a
                    time when the user needs practical guidance.

                16. Do not expose internal technical terms such as database,
                    API, verification repository or Gemini to the user.

                17. Do not treat information in the supplied records as
                    current beyond its recorded verification date.

                CONVERSATIONAL STYLE:

                - Begin with a direct and friendly response.
                - Explain the important information clearly.
                - Use numbered steps when explaining an application process.
                - Mention relevant official links when available.
                - If information is missing, be honest.
                - End with a useful next step when appropriate.

                VERIFIED GOVERNMENT SCHEME INFORMATION:

                """ + schemeContext + """

                CITIZEN'S QUESTION:

                """ + question + """

                Now answer the citizen directly in a clear, friendly,
                accurate and conversational manner.
                """;

        String answer = geminiService.askGemini(prompt);

        return new SchemeAssistantResponse(
                question,
                answer,
                schemes.size()
        );
    }
}
