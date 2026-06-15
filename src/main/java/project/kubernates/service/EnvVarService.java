package project.kubernates.service;
import project.kubernates.dto.EnvVarsRequest;
import project.kubernates.entity.EnvVarRecord;
import project.kubernates.repository.EnvVarRepository;
import io.fabric8.kubernetes.api.model.Secret;
import io.fabric8.kubernetes.api.model.SecretBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnvVarService {

    private final KubernetesClient k8s;
    private final EnvVarRepository envVarRepo;

    // ─── Save / update env vars ──────────────────────────────────────────────

    @Transactional
    public void saveEnvVars(String appName, EnvVarsRequest req) {
        String secretName = appName + "-env";
        List<String> secretKeys = req.getSecretKeys() != null ? req.getSecretKeys() : List.of();

        // Base64-encode all values (K8s Secrets always store base64)
        Map<String, String> encoded = new LinkedHashMap<>();
        req.getVars().forEach((key, value) ->
            encoded.put(key, Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)))
        );

        Secret secret = new SecretBuilder()
            .withNewMetadata()
                .withName(secretName)
                .withNamespace(req.getNamespace())
                .addToLabels("app", appName)
                .addToLabels("managed-by", "kubedeploy")
            .endMetadata()
            .withType("Opaque")
            .withData(encoded)
            .build();

        k8s.secrets()
           .inNamespace(req.getNamespace())
           .createOrReplace(secret);

        log.info("Updated K8s secret {}/{}", req.getNamespace(), secretName);

        // Persist metadata (keys only — never store values in our DB)
        req.getVars().keySet().forEach(key -> {
            EnvVarRecord r = envVarRepo.findByAppName(appName)
                .stream()
                .filter(e -> e.getKey().equals(key))
                .findFirst()
                .orElse(new EnvVarRecord());
            r.setAppName(appName);
            r.setKey(key);
            r.setSecret(secretKeys.contains(key));
            r.setUpdatedAt(LocalDateTime.now());
            envVarRepo.save(r);
        });
    }

    // ─── List env var keys (values masked for secrets) ──────────────────────

    public List<Map<String, Object>> listEnvVars(String appName, String namespace) {
        String secretName = appName + "-env";

        Secret secret = k8s.secrets()
            .inNamespace(namespace)
            .withName(secretName)
            .get();

        List<EnvVarRecord> records = envVarRepo.findByAppName(appName);
        Set<String> secretKeys = new HashSet<>();
        records.forEach(r -> { if (r.isSecret()) secretKeys.add(r.getKey()); });

        if (secret == null || secret.getData() == null) {
            return List.of();
        }

        return secret.getData().entrySet().stream().map(entry -> {
            boolean isSecret = secretKeys.contains(entry.getKey());
            String decoded = isSecret
                ? "••••••••••••"
                : new String(Base64.getDecoder().decode(entry.getValue()), StandardCharsets.UTF_8);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key",    entry.getKey());
            item.put("value",  decoded);
            item.put("secret", isSecret);
            return item;
        }).toList();
    }

    // ─── Delete a single env var ─────────────────────────────────────────────

    @Transactional
    public void deleteEnvVar(String appName, String namespace, String key) {
        String secretName = appName + "-env";

        Secret existing = k8s.secrets()
                .inNamespace(namespace)
                .withName(secretName)
                .get();

        if (existing != null && existing.getData() != null) {

            Map<String, String> data = new HashMap<>(existing.getData());
            data.remove(key);

            Secret updated = new SecretBuilder()
                    .withNewMetadata()
                        .withName(secretName)
                        .withNamespace(namespace)
                        .addToLabels(existing.getMetadata().getLabels())
                    .endMetadata()
                    .withType(existing.getType())
                    .withData(data)
                    .build();

            k8s.secrets()
                    .inNamespace(namespace)
                    .resource(updated)
                    .createOrReplace();
        }

        envVarRepo.deleteByAppNameAndKey(appName, key);
    }
}
