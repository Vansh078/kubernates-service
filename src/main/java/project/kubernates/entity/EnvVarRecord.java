package project.kubernates.entity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "env_vars",uniqueConstraints = @UniqueConstraint(columnNames = {"app_name", "key_name"}))
@Data
@NoArgsConstructor
public class EnvVarRecord {
	@Id 
	@GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "app_name", nullable = false) 
    private String appName;
    
    @Column(name = "key_name", nullable = false) 
    private String key;
    
    @Column(name = "is_secret")                  
    private boolean secret;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

}
