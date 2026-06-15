package project.kubernates.dto;
import project.kubernates.entity.DeploymentRecord;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data 
@NoArgsConstructor 
@AllArgsConstructor

public class DeployResponse {
	private Long   id;
    private String appName;
    private String image;
    private int    replicas;
    private String namespace;
    private String status;
    private String deployedBy;
    private LocalDateTime createdAt;

    public static DeployResponse from(DeploymentRecord r) {
        return new DeployResponse(r.getId(), r.getAppName(), r.getImage(),
            r.getReplicas(), r.getNamespace(), r.getStatus().name(),
            r.getDeployedBy(), r.getCreatedAt());
    }
	

}
