package edu.tianshang.agriculturalproductcode.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "trace_records")
public class TraceRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id")
    private String productId;

    private String action;      // 动作：施肥、采摘、入库、质检
    private String operator;    // 操作人
    private String location;    // 地点
    private String note;        // 备注/详情

    @Column(name = "record_time")
    private LocalDateTime recordTime;

    // 这一步操作在区块链上的交易Hash
    @Column(name = "tx_hash")
    private String txHash;
}