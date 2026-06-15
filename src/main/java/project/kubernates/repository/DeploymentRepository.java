package project.kubernates.repository;
import project.kubernates.entity.DeploymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DeploymentRepository extends JpaRepository<DeploymentRecord, Long> {
	List<DeploymentRecord> findByAppNameOrderByCreatedAtDesc(String appName);
    List<DeploymentRecord> findAllByOrderByCreatedAtDesc();	
	

}
