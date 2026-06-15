package project.kubernates.entity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "deployments")
@Data
@NoArgsConstructor
public class DeploymentRecord {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "app_name", nullable = false) 
    private String appName;
    
    @Column(nullable = false)                    
    private String image;
    
    @Column(nullable = false)                    
    private Integer replicas;
    
    @Column(nullable = false)                    
    private String namespace;
    
    @Column(name = "container_port", nullable = false)
    private Integer containerPort;

    @Column(name = "service_port", nullable = false)
    private Integer servicePort;


    @Column(name = "cpu_request")    
    private String cpuRequest;
    
    @Column(name = "memory_request") 
    private String memoryRequest;
    
    @Column(name = "deployed_by")    
    private String deployedBy;

    @Enumerated(EnumType.STRING)
    private DeployStatus status = DeployStatus.DEPLOYING;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum DeployStatus { DEPLOYING, RUNNING, FAILED, ROLLED_BACK }

}
