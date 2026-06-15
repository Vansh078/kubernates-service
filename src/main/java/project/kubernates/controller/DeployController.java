package project.kubernates.controller;
import project.kubernates.response.ApiResponse;
import project.kubernates.dto.DeployRequest;
import project.kubernates.dto.DeployResponse;
import project.kubernates.entity.DeploymentRecord;
import project.kubernates.service.DeployService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DeployController {

    private final DeployService deployService;

    // POST /api/deploy
    @PostMapping("/deploy")
    public ResponseEntity<ApiResponse<DeployResponse>> deploy(
            @Valid @RequestBody DeployRequest req) {

        DeploymentRecord record = deployService.deploy(req);
        return ResponseEntity.ok(ApiResponse.ok(DeployResponse.from(record)));
    }

    // GET /api/apps?namespace=prod
    @GetMapping("/apps")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listApps(
            @RequestParam(defaultValue = "prod") String namespace) {

        return ResponseEntity.ok(ApiResponse.ok(deployService.listApps(namespace)));
    }

    // GET /api/apps/{name}?namespace=prod
    @GetMapping("/apps/{name}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getApp(
            @PathVariable String name,
            @RequestParam(defaultValue = "prod") String namespace) {

        return ResponseEntity.ok(ApiResponse.ok(deployService.getApp(name, namespace)));
    }

    // PUT /api/apps/{name}/scale?namespace=prod&replicas=3
    @PutMapping("/apps/{name}/scale")
    public ResponseEntity<ApiResponse<String>> scale(
            @PathVariable String name,
            @RequestParam(defaultValue = "prod") String namespace,
            @RequestParam int replicas) {

        deployService.scale(name, namespace, replicas);
        return ResponseEntity.ok(ApiResponse.ok("Scaled to " + replicas + " replicas"));
    }

    // DELETE /api/apps/{name}?namespace=prod
    @DeleteMapping("/apps/{name}")
    public ResponseEntity<ApiResponse<String>> delete(
            @PathVariable String name,
            @RequestParam(defaultValue = "prod") String namespace) {

        deployService.delete(name, namespace);
        return ResponseEntity.ok(ApiResponse.ok("Deleted " + name));
    }
}
