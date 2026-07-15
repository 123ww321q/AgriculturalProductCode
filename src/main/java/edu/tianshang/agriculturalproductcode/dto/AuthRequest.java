package edu.tianshang.agriculturalproductcode.dto;
import lombok.Data;

@Data
public class AuthRequest {
    private String username;
    private String password;
    private String role;     // 注册时用
    private String fullName; // 注册时用
}