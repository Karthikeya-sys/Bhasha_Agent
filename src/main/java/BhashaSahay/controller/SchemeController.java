
package BhashaSahay.controller;

import BhashaSahay.dto.SchemeRequest;
import BhashaSahay.dto.SchemeResponse;
import BhashaSahay.service.SchemeService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schemes")
@CrossOrigin(origins = "http://localhost:5173")
public class SchemeController {

    private final SchemeService schemeService;

    public SchemeController(SchemeService schemeService) {
        this.schemeService = schemeService;
    }

    @PostMapping
    public ResponseEntity<SchemeResponse> createScheme(
            @Valid @RequestBody SchemeRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(schemeService.createScheme(request));
    }

    @GetMapping
    public ResponseEntity<List<SchemeResponse>> getAllSchemes() {
        return ResponseEntity.ok(schemeService.getAllSchemes());
    }

    @GetMapping("/active")
    public ResponseEntity<List<SchemeResponse>> getActiveSchemes() {
        return ResponseEntity.ok(schemeService.getActiveSchemes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SchemeResponse> getSchemeById(
            @PathVariable Long id) {

        return ResponseEntity.ok(schemeService.getSchemeById(id));
    }

    @GetMapping("/search")
    public ResponseEntity<List<SchemeResponse>> searchSchemes(
            @RequestParam String keyword) {

        return ResponseEntity.ok(
                schemeService.searchSchemes(keyword)
        );
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<SchemeResponse>> getByCategory(
            @PathVariable String category) {

        return ResponseEntity.ok(
                schemeService.getSchemesByCategory(category)
        );
    }

    @GetMapping("/authority/{authority}")
    public ResponseEntity<List<SchemeResponse>> getByAuthority(
            @PathVariable String authority) {

        return ResponseEntity.ok(
                schemeService.getSchemesByAuthority(authority)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<SchemeResponse> updateScheme(
            @PathVariable Long id,
            @Valid @RequestBody SchemeRequest request) {

        return ResponseEntity.ok(
                schemeService.updateScheme(id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteScheme(
            @PathVariable Long id) {

        schemeService.deleteScheme(id);
        return ResponseEntity.noContent().build();
    }
}
