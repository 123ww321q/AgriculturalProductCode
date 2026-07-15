package edu.tianshang.agriculturalproductcode.repository;
import edu.tianshang.agriculturalproductcode.entity.Warning;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WarningRepository extends JpaRepository<Warning, Long> {
    List<Warning> findByStatus(String status);
}