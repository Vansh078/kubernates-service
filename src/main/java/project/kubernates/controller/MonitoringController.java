package project.kubernates.controller;
import project.kubernates.response.ApiResponse;
import project.kubernates.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringService monitoringService;

    // GET /api/apps/{name}/pods?namespace=prod
    @GetMapping("/apps/{name}/pods")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getPods(
            @PathVariable String name,
            @RequestParam(defaultValue = "prod") String namespace) {

        return ResponseEntity.ok(ApiResponse.ok(monitoringService.getPods(name, namespace)));
    }

    // GET /api/apps/{name}/events?namespace=prod
    @GetMapping("/apps/{name}/events")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getEvents(
            @PathVariable String name,
            @RequestParam(defaultValue = "prod") String namespace) {

        return ResponseEntity.ok(ApiResponse.ok(monitoringService.getEvents(name, namespace)));
    }

    // GET /api/nodes
    @GetMapping("/nodes")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getNodes() {
        return ResponseEntity.ok(ApiResponse.ok(monitoringService.getNodes()));
    }

    // GET /api/stats?namespace=prod
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats(
            @RequestParam(defaultValue = "prod") String namespace) {

        return ResponseEntity.ok(ApiResponse.ok(monitoringService.getClusterStats(namespace)));
    }
}
