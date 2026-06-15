package project.kubernates.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;
import java.util.Map;
@Data
public class EnvVarsRequest {
	@NotBlank 
	private String namespace = "prod";
	
    @NotNull  
    private Map<String, String> vars;
    
    private List<String> secretKeys;
	

}
