package project.kubernates.service;
import project.kubernates.dto.DeployRequest;
import project.kubernates.entity.DeploymentRecord;
import project.kubernates.repository.DeploymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Slf4j
@Service
@RequiredArgsConstructor
public class RollbackService {

    private final DeploymentRepository deploymentRepo;
    private final DeployService        deployService;

    // ─── Get history for an app ──────────────────────────────────────────────

    public List<DeploymentRecord> getHistory(String appName) {
        return deploymentRepo.findByAppNameOrderByCreatedAtDesc(appName);
    }

    // ─── Rollback to a specific version ID ──────────────────────────────────

    public DeploymentRecord rollback(String appName, Long versionId) {

        DeploymentRecord target = deploymentRepo.findById(versionId)
                .orElseThrow(() ->
                        new NoSuchElementException("Version " + versionId + " not found"));

        if (!target.getAppName().equals(appName)) {
            throw new IllegalArgumentException(
                    "Version does not belong to app " + appName);
        }

        log.info("Rolling back {}: current → version {} (image={})",
                appName,
                versionId,
                target.getImage());

        DeployRequest req = new DeployRequest();

        req.setName(target.getAppName());
        req.setImage(target.getImage());
        req.setReplicas(target.getReplicas());
        req.setNamespace(target.getNamespace());

        req.setContainerPort(
                target.getContainerPort() != null
                        ? target.getContainerPort()
                        : 8080);

        req.setServicePort(
                target.getServicePort() != null
                        ? target.getServicePort()
                        : 8080);

        req.setCpuRequest(
                target.getCpuRequest() != null
                        ? target.getCpuRequest()
                        : "250m");

        req.setMemoryRequest(
                target.getMemoryRequest() != null
                        ? target.getMemoryRequest()
                        : "512Mi");

        req.setDeployedBy("rollback");

        DeploymentRecord newRecord = deployService.deploy(req);

        newRecord.setStatus(
                DeploymentRecord.DeployStatus.DEPLOYING);

        target.setStatus(
                DeploymentRecord.DeployStatus.ROLLED_BACK);

        deploymentRepo.save(target);

        return newRecord;
    }
}
