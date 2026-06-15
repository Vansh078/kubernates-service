package project.kubernates.repository;
import project.kubernates.entity.EnvVarRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
@Repository
public interface EnvVarRepository extends JpaRepository<EnvVarRecord, Long> {
    List<EnvVarRecord> findByAppName(String appName);

    @Modifying
    @Query("DELETE FROM EnvVarRecord e WHERE e.appName = :appName AND e.key = :key")
    void deleteByAppNameAndKey(@Param("appName") String appName, @Param("key") String key);
}
