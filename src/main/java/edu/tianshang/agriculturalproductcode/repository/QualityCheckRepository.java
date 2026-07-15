package edu.tianshang.agriculturalproductcode.repository;
import edu.tianshang.agriculturalproductcode.entity.QualityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QualityCheckRepository extends JpaRepository<QualityCheck, Long> {
    List<QualityCheck> findByProductId(String productId);
    // 【必须添加这一行，否则 Service 依然会报错】
    List<QualityCheck> findByStatus(String status);
}
