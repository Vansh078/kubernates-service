package project.kubernates.controller;

import project.kubernates.response.ApiResponse;
import project.kubernates.entity.DeploymentRecord;
import project.kubernates.service.RollbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/apps/{name}")
@RequiredArgsConstructor
public class HistoryController {

    private final RollbackService rollbackService;

    // GET /api/apps/{name}/history
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<DeploymentRecord>>> getHistory(
            @PathVariable String name) {

        return ResponseEntity.ok(ApiResponse.ok(rollbackService.getHistory(name)));
    }

    // POST /api/apps/{name}/rollback
    // Body: { "version": 42 }
    @PostMapping("/rollback")
    public ResponseEntity<ApiResponse<DeploymentRecord>> rollback(
            @PathVariable String name,
            @RequestBody Map<String, Long> body) {

        Long versionId = body.get("version");
        if (versionId == null) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("version is required"));
        }

        DeploymentRecord record = rollbackService.rollback(name, versionId);
        return ResponseEntity.ok(ApiResponse.ok(record));
    }
}
