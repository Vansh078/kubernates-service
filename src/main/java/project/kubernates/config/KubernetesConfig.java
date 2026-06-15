package project.kubernates.config;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration

public class KubernetesConfig {
	@Bean
    public KubernetesClient kubernetesClient() {
        // Auto-detects: in-cluster ServiceAccount or ~/.kube/config locally
        return new KubernetesClientBuilder().build();
    }
	

}
