
package BhashaSahay.controller;

import BhashaSahay.dto.KnowledgeImportResponse;
import BhashaSahay.service.GovernmentKnowledgeImportService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/government-imports")
public class GovernmentKnowledgeImportController {

    private final GovernmentKnowledgeImportService importService;

    public GovernmentKnowledgeImportController(
            GovernmentKnowledgeImportService importService
    ) {
        this.importService = importService;
    }

    @PostMapping("/source/{sourceId}")
    public ResponseEntity<KnowledgeImportResponse> importSource(
            @PathVariable Long sourceId
    ) {
        return ResponseEntity.ok(
                importService.importSource(sourceId)
        );
    }

    @GetMapping
    public ResponseEntity<List<KnowledgeImportResponse>> getAllJobs() {
        return ResponseEntity.ok(
                importService.getAllJobs()
        );
    }

    @GetMapping("/source/{sourceId}")
    public ResponseEntity<List<KnowledgeImportResponse>> getJobsBySource(
            @PathVariable Long sourceId
    ) {
        return ResponseEntity.ok(
                importService.getJobsBySource(sourceId)
        );
    }
}
