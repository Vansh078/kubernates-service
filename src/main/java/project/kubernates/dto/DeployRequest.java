package project.kubernates.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class DeployRequest {

    @NotBlank(message = "App name is required")
    @Pattern(
        regexp = "^[a-z0-9-]+$",
        message = "Name must be lowercase alphanumeric with dashes"
    )
    private String name;

    @NotBlank(message = "Container image is required")
    private String image;

    @Min(1)
    @Max(20)
    private int replicas = 1;

    @NotBlank
    private String namespace = "prod";

    @Min(value = 1, message = "Container port must be between 1 and 65535")
    @Max(value = 65535, message = "Container port must be between 1 and 65535")
    private int containerPort = 8080;

    @Min(value = 1, message = "Service port must be between 1 and 65535")
    @Max(value = 65535, message = "Service port must be between 1 and 65535")
    private int servicePort = 8080;

    private String cpuRequest = "250m";

    private String memoryRequest = "512Mi";

    private String deployedBy;
}