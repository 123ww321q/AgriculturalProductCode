package edu.tianshang.agriculturalproductcode.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "quality_checks")
public class QualityCheck {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productId;       // 关联溯源码
    private String checkItem;       // 检测项目 (如：在售抽检、保质期检查)
    private String standard;        // 执行标准
    private String checkResult;     // 判定结果: "PASS" (合格), "FAIL" (不合格)
    private String resultValue;     // 真实检测数值/状态 (如：0.02mg/kg、正常)
    private String samplingInfo;    // 抽样地点信息
    private String attachment;      // 报告附件文件名
    private String orgName;         // 检测机构
    private String inspector;       // 检测员
    private String auditor;         // 审核人
    private String status;          // 状态: PENDING (待审核), APPROVED (已发布)
    private LocalDateTime checkTime;
}