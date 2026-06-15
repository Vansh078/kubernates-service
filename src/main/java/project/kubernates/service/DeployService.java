package project.kubernates.service;
import project.kubernates.dto.DeployRequest;
import project.kubernates.entity.DeploymentRecord;

import project.kubernates.repository.DeploymentRepository;
import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.fabric8.kubernetes.api.model.Service;
import java.util.*;

@Slf4j
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class DeployService {

    private final KubernetesClient k8s;
    private final DeploymentRepository deploymentRepo;

    // ─── Deploy (create or update) ──────────────────────────────────────────

    public DeploymentRecord deploy(DeployRequest req) {
        log.info("Deploying app={} image={} replicas={} ns={}",
                 req.getName(), req.getImage(), req.getReplicas(), req.getNamespace());

        Deployment deployment = buildDeployment(req);

        // createOrReplace: if deployment exists → replace; if not → create
        k8s.apps().deployments()
           .inNamespace(req.getNamespace())
           .createOrReplace(deployment);

        // Also ensure a ClusterIP Service exists so pods are reachable internally
        ensureService(req);

        // Persist history record
        DeploymentRecord record = buildRecord(req);
        return deploymentRepo.save(record);
    }

    // ─── List all deployments in a namespace ────────────────────────────────

    public List<Map<String, Object>> listApps(String namespace) {
        return k8s.apps().deployments()
            .inNamespace(namespace)
            .list()
            .getItems()
            .stream()
            .map(this::toAppSummary)
            .toList();
    }

    // ─── Get a single deployment ─────────────────────────────────────────────

    public Map<String, Object> getApp(String name, String namespace) {
        Deployment d = k8s.apps().deployments()
            .inNamespace(namespace)
            .withName(name)
            .get();
        if (d == null) throw new NoSuchElementException("Deployment " + name + " not found");
        return toAppSummary(d);
    }

    // ─── Scale replicas ──────────────────────────────────────────────────────

    public void scale(String name, String namespace, int replicas) {
        log.info("Scaling {}/{} to {} replicas", namespace, name, replicas);
        k8s.apps().deployments()
           .inNamespace(namespace)
           .withName(name)
           .scale(replicas);
    }

    // ─── Delete deployment ───────────────────────────────────────────────────

    public void delete(String name, String namespace) {
        log.info("Deleting {}/{}", namespace, name);
        k8s.apps().deployments().inNamespace(namespace).withName(name).delete();
        k8s.services().inNamespace(namespace).withName(name + "-svc").delete();
    }

    // ─── Build Fabric8 Deployment object ────────────────────────────────────

    private Deployment buildDeployment(DeployRequest req) {

        return new DeploymentBuilder()
            .withNewMetadata()
                .withName(req.getName())
                .withNamespace(req.getNamespace())
                .addToLabels("app", req.getName())
                .addToLabels("managed-by", "kubedeploy")
            .endMetadata()

            .withNewSpec()
                .withReplicas(req.getReplicas())

                .withNewSelector()
                    .addToMatchLabels("app", req.getName())
                .endSelector()

                .withNewTemplate()
                    .withNewMetadata()
                        .addToLabels("app", req.getName())
                    .endMetadata()

                    .withNewSpec()
                        .addNewContainer()
                            .withName(req.getName())
                            .withImage(req.getImage())

                            .addNewPort()
                                .withContainerPort(req.getContainerPort())
                                .withName("http")
                            .endPort()

                            .withNewResources()
                                .addToRequests("cpu",
                                        new Quantity(req.getCpuRequest()))
                                .addToRequests("memory",
                                        new Quantity(req.getMemoryRequest()))
                                .addToLimits("cpu",
                                        new Quantity(req.getCpuRequest()))
                                .addToLimits("memory",
                                        new Quantity(req.getMemoryRequest()))
                            .endResources()

                            // Environment variables from Secret
                            .addNewEnvFrom()
                                .withNewSecretRef()
                                    .withName(req.getName() + "-env")
                                    .withOptional(true)
                                .endSecretRef()
                            .endEnvFrom()

                            // Liveness Probe
                            .withNewLivenessProbe()
                                .withNewHttpGet()
                                    .withPath("/")
                                    .withNewPort(req.getContainerPort())
                                .endHttpGet()
                                .withInitialDelaySeconds(15)
                                .withPeriodSeconds(20)
                            .endLivenessProbe()

                            // Readiness Probe
                            .withNewReadinessProbe()
                                .withNewHttpGet()
                                    .withPath("/")
                                    .withNewPort(req.getContainerPort())
                                .endHttpGet()
                                .withInitialDelaySeconds(5)
                                .withPeriodSeconds(10)
                            .endReadinessProbe()

                        .endContainer()
                    .endSpec()

                .endTemplate()

                // Rolling Update Strategy
                .withNewStrategy()
                    .withType("RollingUpdate")
                    .withNewRollingUpdate()
                        .withNewMaxSurge(1)
                        .withNewMaxUnavailable(0)
                    .endRollingUpdate()
                .endStrategy()

            .endSpec()
            .build();
    }

    // ─── Create a ClusterIP Service for the deployment ───────────────────────

    private void ensureService(DeployRequest req) {

        String svcName = req.getName() + "-svc";

        Service existing = k8s.services()
                .inNamespace(req.getNamespace())
                .withName(svcName)
                .get();

        if (existing != null) {
            return;
        }

        Service svc = new ServiceBuilder()
                .withNewMetadata()
                    .withName(svcName)
                    .withNamespace(req.getNamespace())
                    .addToLabels("app", req.getName())
                .endMetadata()
                .withNewSpec()
                    .withSelector(Map.of("app", req.getName()))
                    .addNewPort()
                        .withPort(req.getServicePort())
                        .withNewTargetPort(req.getContainerPort())
                        .withName("http")
                    .endPort()
                    .withType("ClusterIP")
                .endSpec()
                .build();

        k8s.services()
                .inNamespace(req.getNamespace())
                .create(svc);

        log.info("Created service {}/{}", req.getNamespace(), svcName);
    }
    // ─── Build DB record ─────────────────────────────────────────────────────

    private DeploymentRecord buildRecord(DeployRequest req) {

        DeploymentRecord r = new DeploymentRecord();

        r.setAppName(req.getName());
        r.setImage(req.getImage());
        r.setReplicas(req.getReplicas());
        r.setNamespace(req.getNamespace());

        r.setContainerPort(req.getContainerPort());
        r.setServicePort(req.getServicePort());

        r.setCpuRequest(req.getCpuRequest());
        r.setMemoryRequest(req.getMemoryRequest());
        r.setDeployedBy(
            req.getDeployedBy() != null
                ? req.getDeployedBy()
                : "api"
        );

        return r;
    }

    // ─── Map Deployment → summary DTO ────────────────────────────────────────

    private Map<String, Object> toAppSummary(Deployment d) {
        var spec   = d.getSpec();
        var status = d.getStatus();
        int desired = spec.getReplicas() != null ? spec.getReplicas() : 0;
        int ready   = status.getReadyReplicas() != null ? status.getReadyReplicas() : 0;

        String phase;
        if (ready == desired && desired > 0)          phase = "Running";
        else if (status.getUnavailableReplicas() != null) phase = "Deploying";
        else                                               phase = "Stopped";

        String image = spec.getTemplate().getSpec()
                           .getContainers().get(0).getImage();

        return Map.of(
            "name",          d.getMetadata().getName(),
            "namespace",     d.getMetadata().getNamespace(),
            "image",         image,
            "replicas",      desired,
            "readyReplicas", ready,
            "status",        phase,
            "creationTime",  d.getMetadata().getCreationTimestamp()
        );
    }
}

