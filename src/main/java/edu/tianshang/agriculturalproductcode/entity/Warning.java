package edu.tianshang.agriculturalproductcode.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "warnings")
public class Warning {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;      // 预警类型：质量预警、流转超时、参数异常
    private String message;   // 预警描述内容
    private String productId; // 关联的溯源码

    // --- 新增功能字段 ---
    private String level;     // 等级：FATAL (致命-红), SERIOUS (严重-橙), NORMAL (一般-蓝)
    private String status;    // 状态：PENDING (待指派), PROCESSING (处理中), CLOSED (已关闭)
    private String assignee;  // 当前责任处理人
    private String handleNote;// 处理结果/复盘备注
    private String evidence;  // 附件链接 (现场照片/整改报告)

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}