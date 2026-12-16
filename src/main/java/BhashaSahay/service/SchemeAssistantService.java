
package BhashaSahay.service;

import BhashaSahay.dto.SchemeAssistantResponse;
import BhashaSahay.entity.Scheme;
import BhashaSahay.entity.SchemeVerification;
import BhashaSahay.repository.SchemeRepository;
import BhashaSahay.repository.SchemeVerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

        // Retrieve all active schemes, including those awaiting review.
        List<Scheme> schemes = schemeRepository.findByActiveTrue();

        if (schemes.isEmpty()) {
            return new SchemeAssistantResponse(
                    question,
                    "I can help you explore government schemes. "
                            + "Our current catalogue does not contain any active "
                            + "scheme records. I can still provide general guidance "
                            + "and direct you to the relevant official government portal.",
                    0
            );
        }

        // Load verification information for all schemes.
        List<SchemeVerification> verificationRecords =
                verificationRepository.findAll();

        Map<Long, SchemeVerification> verificationMap = new HashMap<>();

        for (SchemeVerification record : verificationRecords) {

            Long schemeId = record.getSchemeId();

            if (schemeId == null) {
                continue;
            }

            SchemeVerification existing = verificationMap.get(schemeId);

            // If multiple records exist, prefer VERIFIED information.
            if (existing == null
                    || "VERIFIED".equalsIgnoreCase(
                    record.getVerificationStatus())) {

                verificationMap.put(schemeId, record);
            }
        }

        StringBuilder schemeContext = new StringBuilder();

        for (Scheme scheme : schemes) {

            SchemeVerification verification =
                    verificationMap.get(scheme.getId());

            String status = verification == null
                    || verification.getVerificationStatus() == null
                    ? "NEEDS_REVIEW"
                    : verification.getVerificationStatus().toUpperCase();

            schemeContext.append("\n\n================================\n");
            schemeContext.append("SCHEME RECORD\n");
            schemeContext.append("================================\n");

            schemeContext.append("Scheme name: ")
                    .append(scheme.getName()).append("\n");

            schemeContext.append("Verification status: ")
                    .append(status).append("\n");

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

            if (verification != null) {

                schemeContext.append("Information source: ")
                        .append(verification.getSourceUrl()).append("\n");

                schemeContext.append("Source name: ")
                        .append(verification.getSourceName()).append("\n");

                schemeContext.append("Application URL: ")
                        .append(verification.getApplicationUrl()).append("\n");

                schemeContext.append("Last verified date: ")
                        .append(verification.getLastVerifiedAt()).append("\n");

                schemeContext.append("Verification notes: ")
                        .append(verification.getVerificationNotes()).append("\n");
            } else {
                schemeContext.append(
                        "Verification information: Not yet recorded.\n"
                );
            }
        }

        String prompt = """
                You are BhashaSahay, a friendly, reliable and multilingual
                government assistance conversational assistant.

                Your purpose is to help citizens discover government schemes
                and understand government services.

                The user may ask about any subject covered by the supplied
                government scheme records.

                IMPORTANT: THE SUPPLIED RECORDS HAVE DIFFERENT
                VERIFICATION STATUSES.

                VERIFIED RECORDS:
                - These records have been marked VERIFIED.
                - You may explain their supplied scheme information.
                - Do not claim the information is current beyond its
                  recorded verification date.

                NEEDS_REVIEW RECORDS:
                - These records are available for discovery only.
                - You may tell the citizen that the scheme appears in
                  the catalogue.
                - Clearly explain that its details are awaiting review.
                - Do not present its benefits, eligibility, documents,
                  application process or amounts as confirmed facts.
                - Do not make an eligibility decision using these records.
                - Direct the citizen to the supplied official source
                  for confirmation.

                OUTDATED OR DISCONTINUED RECORDS:
                - Clearly explain their recorded status.
                - Do not recommend them as currently available schemes.

                RESPONSE RULES:

                1. Understand the actual question before answering.

                2. Identify the scheme or schemes most relevant to
                   the citizen's question.

                3. Do not list every scheme when the citizen asks
                   about one particular scheme.

                4. For broad discovery questions, mention relevant
                   schemes separately and explain their purpose.

                5. Never invent scheme names, benefits, eligibility
                   criteria, income limits, age limits, documents,
                   fees, deadlines or application links.

                6. Never guarantee that a person is officially eligible.

                7. Do not treat NEEDS_REVIEW records as verified facts.

                8. If no relevant scheme is present in the supplied
                   records, explain this honestly and provide general
                   guidance using your existing knowledge.

                9. Do not pretend to have checked a live government portal.

                10. Reply in the same language as the user whenever possible,
                    including Telugu, Hindi and English.

                11. Use simple everyday language that ordinary citizens
                    can understand.

                12. Do not expose internal technical terms such as database,
                    API, repository or Gemini.

                13. Mention relevant official source links when available.
                    Never invent a link.

                14. For a government scheme or service question, give a
                    detailed, well-organised answer in the citizen's language.
                    Use clear headings and numbered steps where useful. Include
                    only relevant details that are present in the supplied
                    record: purpose, benefits, eligible people, eligibility,
                    documents, online/offline application steps, submission
                    location, tracking, official link, and details that need
                    official confirmation. Do not add a section merely to fill
                    space when the record does not contain that information.

                SCHEME CATALOGUE:
                """ + schemeContext + """

                CITIZEN'S QUESTION:
                """ + question + """

                Answer the citizen directly. Select only relevant schemes
                and clearly communicate their verification status.
                """;

        String answer = geminiService.askGemini(prompt);

        return new SchemeAssistantResponse(
                question,
                answer,
                schemes.size()
        );
    }
}
