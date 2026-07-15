package edu.tianshang.agriculturalproductcode.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "sys_logs")
public class SysLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String operator;
    private String action;
    private String module;
    private String content;
    private String ip;
    private LocalDateTime createTime;
}