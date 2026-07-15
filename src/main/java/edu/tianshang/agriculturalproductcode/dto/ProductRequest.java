package edu.tianshang.agriculturalproductcode.dto;

import lombok.Data;

@Data
public class ProductRequest {
    private String name;
    private String category;
    private String origin;
    private String operator;
    private String destination;

    // --- 新增字段 ---
    private String routePoints; // 前端传来的坐标点 JSON 字符串
    private Boolean isCustomRoute; // 是否为自定义路线
    private String plannedRoute;   // 路线文字描述
}