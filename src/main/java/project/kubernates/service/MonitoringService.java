package project.kubernates.service;

import io.fabric8.kubernetes.api.model.Node;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final KubernetesClient k8s;

    // ─── Pod list for an app ─────────────────────────────────────────────────

    public List<Map<String, Object>> getPods(String appName, String namespace) {
        return k8s.pods()
            .inNamespace(namespace)
            .withLabel("app", appName)
            .list()
            .getItems()
            .stream()
            .map(this::toPodInfo)
            .toList();
    }

    // ─── Events for an app ───────────────────────────────────────────────────

    public List<Map<String, Object>> getEvents(String appName, String namespace) {
        return k8s.v1().events()
            .inNamespace(namespace)
            .list()
            .getItems()
            .stream()
            .filter(e -> e.getInvolvedObject().getName() != null
                      && e.getInvolvedObject().getName().startsWith(appName))
            .sorted(Comparator.comparing(
                e -> e.getLastTimestamp() != null ? e.getLastTimestamp() : "",
                Comparator.reverseOrder()))
            .limit(20)
            .map(e -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type",          e.getType());
                m.put("reason",        e.getReason());
                m.put("message",       e.getMessage());
                m.put("lastTimestamp", e.getLastTimestamp());
                m.put("object",        e.getInvolvedObject().getName());
                return m;
            })
            .toList();
    }

    // ─── Cluster nodes ───────────────────────────────────────────────────────

    public List<Map<String, Object>> getNodes() {
        return k8s.nodes().list().getItems()
            .stream()
            .map(this::toNodeInfo)
            .toList();
    }

    // ─── Pod summary across all namespaces ───────────────────────────────────

    public Map<String, Object> getClusterStats(String namespace) {
        var pods = k8s.pods().inNamespace(namespace).list().getItems();
        var deployments = k8s.apps().deployments().inNamespace(namespace).list().getItems();

        long running  = pods.stream().filter(p -> "Running".equals(p.getStatus().getPhase())).count();
        long pending  = pods.stream().filter(p -> "Pending".equals(p.getStatus().getPhase())).count();
        long failed   = pods.stream().filter(p -> "Failed".equals(p.getStatus().getPhase())).count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalPods",       pods.size());
        stats.put("runningPods",     running);
        stats.put("pendingPods",     pending);
        stats.put("failedPods",      failed);
        stats.put("totalDeployments", deployments.size());
        return stats;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Map<String, Object> toPodInfo(Pod pod) {
        var status = pod.getStatus();
        int restarts = 0;
        if (status.getContainerStatuses() != null && !status.getContainerStatuses().isEmpty()) {
            restarts = status.getContainerStatuses().get(0).getRestartCount();
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name",      pod.getMetadata().getName());
        m.put("status",    status.getPhase());
        m.put("node",      pod.getSpec().getNodeName());
        m.put("podIp",     status.getPodIP());
        m.put("startTime", status.getStartTime());
        m.put("restarts",  restarts);
        return m;
    }

    private Map<String, Object> toNodeInfo(Node node) {
        var info     = node.getStatus().getNodeInfo();
        var capacity = node.getStatus().getCapacity();
        var cond     = node.getStatus().getConditions();

        String ready = cond.stream()
            .filter(c -> "Ready".equals(c.getType()))
            .map(c -> c.getStatus())
            .findFirst().orElse("Unknown");

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name",            node.getMetadata().getName());
        m.put("status",          "True".equals(ready) ? "Ready" : "NotReady");
        m.put("kubeletVersion",  info.getKubeletVersion());
        m.put("osImage",         info.getOsImage());
        m.put("cpuCapacity",     capacity.get("cpu") != null    ? capacity.get("cpu").toString()    : "?");
        m.put("memoryCapacity",  capacity.get("memory") != null ? capacity.get("memory").toString() : "?");
        m.put("creationTime",    node.getMetadata().getCreationTimestamp());
        return m;
    }
}
