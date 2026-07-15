package edu.tianshang.agriculturalproductcode.dto;

import lombok.Data;

@Data
public class TraceActionRequest {
    private String action;   // 例如：TRANSPORT_START
    private String location; // 当前位置
    private String note;     // 备注 (如：温度25度)
    private String operator; // 操作人
}