package edu.tianshang.agriculturalproductcode.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "sys_users")
public class SysUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String username;
    private String password;
    private String role;     // ADMIN, FARMER, LOGISTICS, INSPECTOR
    private String fullName;

    // --- 新增管理字段 ---
    private String phone;
    private String status;   // ENABLED, DISABLED
    private String signature;// 电子签名图片文件名
    private LocalDateTime lastLogin;
    private LocalDateTime createTime;
}