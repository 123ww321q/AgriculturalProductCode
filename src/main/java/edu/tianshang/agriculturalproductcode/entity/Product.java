package edu.tianshang.agriculturalproductcode.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "products")
public class Product {
    @Id
    @Column(length = 64)
    private String id; // 唯一溯源码 (UUID)

    private String name;        // 产品名称
    private String category;    // 品类 (水果/蔬菜/肉禽)
    private String origin;      // 产地

    @Column(name = "current_owner_msp")
    private String currentOwnerMsp; // 当前拥有者组织ID

    private String status;      // 状态

    @Column(name = "create_time")
    private LocalDateTime createTime;

    @Column(name = "update_time")
    private LocalDateTime updateTime;

    @Column(name = "tx_id")
    private String txId;

    @Column(name = "current_location")
    private String currentLocation;

    @Column(name = "creator")
    private String creator;

    // --- 新增：对接数据库中缺失的路线与终点字段 ---

    @Column(name = "destination")
    private String destination;     // 终点目的地名称

    @Column(name = "dest_coords")
    private String destCoords;      // 终点坐标

    @Column(name = "planned_route")
    private String plannedRoute;    // 规划路线描述

    @Column(name = "route_name")
    private String routeName;       // 路线名称

    // --- 核心修改：增加路线存储字段 ---
    @Lob // 声明为大对象，存储数千个坐标点
    @Column(name = "route_points", columnDefinition = "LONGTEXT")
    private String routePoints; // 存储 JSON 字符串形式的坐标数组 [[lat,lng],...]

    @Column(name = "is_custom_route")
    private Boolean isCustomRoute;  // 是否为自定义路线
}