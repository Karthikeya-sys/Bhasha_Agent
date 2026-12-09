
package BhashaSahay.controller;

import BhashaSahay.entity.ImportedKnowledgeRecord;
import BhashaSahay.repository.ImportedKnowledgeRecordRepository;
import BhashaSahay.service.GovernmentKnowledgeExtractionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/government-imports")
public class GovernmentKnowledgeExtractionController {

    private final GovernmentKnowledgeExtractionService extractionService;
    private final ImportedKnowledgeRecordRepository recordRepository;

    public GovernmentKnowledgeExtractionController(
            GovernmentKnowledgeExtractionService extractionService,
            ImportedKnowledgeRecordRepository recordRepository) {

        this.extractionService = extractionService;
        this.recordRepository = recordRepository;
    }

    @PostMapping("/job/{jobId}/extract")
    public ResponseEntity<List<ImportedKnowledgeRecord>> extractRecords(
            @PathVariable Long jobId) {

        List<ImportedKnowledgeRecord> records =
                extractionService.extract(jobId);

        return ResponseEntity.ok(records);
    }

    @GetMapping("/records")
    public ResponseEntity<List<ImportedKnowledgeRecord>> getAllRecords() {

        return ResponseEntity.ok(
                recordRepository.findAllByOrderByExtractedAtDesc());
    }

    @GetMapping("/records/status/{status}")
    public ResponseEntity<List<ImportedKnowledgeRecord>> getRecordsByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(
                recordRepository
                        .findByReviewStatusOrderByExtractedAtDesc(status));
    }

    @GetMapping("/records/job/{jobId}")
    public ResponseEntity<List<ImportedKnowledgeRecord>> getRecordsByJob(
            @PathVariable Long jobId) {

        return ResponseEntity.ok(
                recordRepository.findByImportJobId(jobId));
    }
}
