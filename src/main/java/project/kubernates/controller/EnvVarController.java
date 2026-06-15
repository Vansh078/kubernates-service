package project.kubernates.controller;
import project.kubernates.response.ApiResponse;
import project.kubernates.dto.EnvVarsRequest;
import project.kubernates.service.EnvVarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/apps/{name}/env")
@RequiredArgsConstructor
public class EnvVarController {

    private final EnvVarService envVarService;

    // GET /api/apps/{name}/env?namespace=prod
    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listEnvVars(
            @PathVariable String name,
            @RequestParam(defaultValue = "prod") String namespace) {

        return ResponseEntity.ok(ApiResponse.ok(envVarService.listEnvVars(name, namespace)));
    }

    // PUT /api/apps/{name}/env
    // Body: { "namespace": "prod", "vars": { "KEY": "val" }, "secretKeys": ["KEY"] }
    @PutMapping
    public ResponseEntity<ApiResponse<String>> saveEnvVars(
            @PathVariable String name,
            @Valid @RequestBody EnvVarsRequest req) {

        envVarService.saveEnvVars(name, req);
        return ResponseEntity.ok(ApiResponse.ok("Environment variables updated"));
    }

    // DELETE /api/apps/{name}/env/{key}?namespace=prod
    @DeleteMapping("/{key}")
    public ResponseEntity<ApiResponse<String>> deleteEnvVar(
            @PathVariable String name,
            @PathVariable String key,
            @RequestParam(defaultValue = "prod") String namespace) {

        envVarService.deleteEnvVar(name, namespace, key);
        return ResponseEntity.ok(ApiResponse.ok("Deleted " + key));
    }
}

