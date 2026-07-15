package edu.tianshang.agriculturalproductcode.repository;

import edu.tianshang.agriculturalproductcode.entity.TraceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TraceRecordRepository extends JpaRepository<TraceRecord, Long> {
    // 根据产品ID查询所有流转记录，按时间倒序
    List<TraceRecord> findByProductIdOrderByRecordTimeDesc(String productId);
}