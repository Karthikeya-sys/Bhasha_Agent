
package BhashaSahay.controller;

import BhashaSahay.dto.GovernmentServiceRequest;
import BhashaSahay.dto.GovernmentServiceResponse;
import BhashaSahay.service.GovernmentServiceManager;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/government-services")
@CrossOrigin(origins = "http://localhost:5173")
public class GovernmentServiceController {

    private final GovernmentServiceManager serviceManager;

    public GovernmentServiceController(GovernmentServiceManager serviceManager) {
        this.serviceManager = serviceManager;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GovernmentServiceResponse create(
            @Valid @RequestBody GovernmentServiceRequest request) {
        return serviceManager.create(request);
    }

    @GetMapping
    public List<GovernmentServiceResponse> getAll() {
        return serviceManager.getAll();
    }

    @GetMapping("/{id}")
    public GovernmentServiceResponse getById(@PathVariable Long id) {
        return serviceManager.getById(id);
    }

    @GetMapping("/search")
    public List<GovernmentServiceResponse> search(
            @RequestParam String keyword) {
        return serviceManager.search(keyword);
    }

    @GetMapping("/category/{category}")
    public List<GovernmentServiceResponse> getByCategory(
            @PathVariable String category) {
        return serviceManager.getByCategory(category);
    }

    @GetMapping("/authority/{authority}")
    public List<GovernmentServiceResponse> getByAuthority(
            @PathVariable String authority) {
        return serviceManager.getByAuthority(authority);
    }

    @PutMapping("/{id}")
    public GovernmentServiceResponse update(
            @PathVariable Long id,
            @Valid @RequestBody GovernmentServiceRequest request) {
        return serviceManager.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) {
        serviceManager.deactivate(id);
    }
}
