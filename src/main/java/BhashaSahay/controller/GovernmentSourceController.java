
package BhashaSahay.controller;

import BhashaSahay.dto.GovernmentSourceRequest;
import BhashaSahay.dto.GovernmentSourceResponse;
import BhashaSahay.service.GovernmentSourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/government-sources")
public class GovernmentSourceController {

    private final GovernmentSourceService service;

    public GovernmentSourceController(GovernmentSourceService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<GovernmentSourceResponse> create(
            @Valid @RequestBody GovernmentSourceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<GovernmentSourceResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<GovernmentSourceResponse> getById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.getById(id));
    }

    @GetMapping("/search")
    public ResponseEntity<List<GovernmentSourceResponse>> search(
            @RequestParam String keyword
    ) {
        return ResponseEntity.ok(service.search(keyword));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GovernmentSourceResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody GovernmentSourceRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @PatchMapping("/{id}/check")
    public ResponseEntity<GovernmentSourceResponse> updateCheckDate(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.updateCheckDate(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deactivate(
            @PathVariable Long id
    ) {
        service.deactivate(id);

        return ResponseEntity.ok(
                Map.of("message", "Government source deactivated successfully")
        );
    }
}
