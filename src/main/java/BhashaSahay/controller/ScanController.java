
package BhashaSahay.controller;

import BhashaSahay.dto.ScanResponse;
import BhashaSahay.service.ScanService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/scan")
@CrossOrigin(origins = "http://localhost:5173")
public class ScanController {

    private final ScanService scanService;

    public ScanController(ScanService scanService) {
        this.scanService = scanService;
    }

    @PostMapping(
            value = "/image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ScanResponse scanImage(
            @RequestPart("image") MultipartFile image,
            @RequestParam(defaultValue = "en") String language) {

        return scanService.scanImage(image, language);
    }
}
