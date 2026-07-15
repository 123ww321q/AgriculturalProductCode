package edu.tianshang.agriculturalproductcode.controller;

import edu.tianshang.agriculturalproductcode.dto.ProductRequest;
import edu.tianshang.agriculturalproductcode.dto.TraceActionRequest;
import edu.tianshang.agriculturalproductcode.entity.Product;
import edu.tianshang.agriculturalproductcode.entity.QualityCheck;
import edu.tianshang.agriculturalproductcode.entity.Warning;
import edu.tianshang.agriculturalproductcode.service.TraceabilityService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/trace")
@CrossOrigin(origins = "*")
public class ProductController {

    @Autowired
    private TraceabilityService traceabilityService;

    // ==================== 1. 基础产品管理 ====================

    /**
     * 农场端：录入新产品
     */
    @PostMapping("/create")
    public ResponseEntity<Product> createProduct(@RequestBody ProductRequest request) {
        Product product = traceabilityService.createProduct(request);
        return ResponseEntity.ok(product);
    }

    /**
     * 获取所有产品列表
     */
    @GetMapping("/list")
    public ResponseEntity<List<Product>> getList() {
        return ResponseEntity.ok(traceabilityService.getAllProducts());
    }

    /**
     * 修改产品基本信息 (编辑功能)
     */
    @PutMapping("/{productId}")
    public ResponseEntity<String> updateProductInfo(
            @PathVariable String productId,
            @RequestBody ProductRequest request) {
        traceabilityService.updateProductInfo(productId, request);
        return ResponseEntity.ok("信息修改成功");
    }

    // ==================== 2. 流转与溯源查询 ====================

    /**
     * 更新流转状态 (物流/加工打点)
     */
    @PostMapping("/{productId}/update")
    public ResponseEntity<String> updateStatus(
            @PathVariable String productId,
            @RequestBody TraceActionRequest request) {
        traceabilityService.addTraceRecord(productId, request);
        return ResponseEntity.ok("流转信息已更新并上链");
    }

    /**
     * 消费者查询：获取全流程溯源档案
     */
    @GetMapping("/{productId}")
    public ResponseEntity<Map<String, Object>> getTraceability(@PathVariable String productId) {
        return ResponseEntity.ok(traceabilityService.getFullTraceability(productId));
    }

    /**
     * 下载溯源安全认证报告 (文本/PDF)
     */
    @GetMapping("/{productId}/report")
    public void downloadTraceReport(@PathVariable String productId, HttpServletResponse response) throws IOException {
        traceabilityService.exportTraceReport(productId, response);
    }

    // ==================== 3. 质量与检测管理 ====================

    /**
     * A. 质检结果手动录入
     */
    @PostMapping("/{productId}/quality")
    public ResponseEntity<String> addQuality(@PathVariable String productId, @RequestBody Map<String, String> body) {
        QualityCheck qc = new QualityCheck();
        qc.setProductId(productId);
        qc.setCheckItem(body.get("checkItem"));
        qc.setCheckResult(body.get("checkResult"));
        qc.setResultValue(body.get("resultValue"));
        qc.setStandard(body.get("standard"));
        qc.setSamplingInfo(body.get("samplingLocation"));
        qc.setOrgName(body.get("orgName"));
        qc.setAttachment(body.get("attachment"));
        qc.setInspector(body.get("inspector"));

        traceabilityService.addQualityCheck(qc);
        return ResponseEntity.ok("质检记录已提交，等待审核上链");
    }

    /**
     * B. 下载 Excel 质检批量导入模板
     */
    @GetMapping("/quality/template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        traceabilityService.downloadQualityTemplate(response);
    }

    /**
     * C. 批量导入 Excel 质检报告
     */
    @PostMapping("/quality/import")
    public ResponseEntity<String> importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        traceabilityService.importQualityExcel(file);
        return ResponseEntity.ok("批量导入成功");
    }

    /**
     * D. 上传真实附件 (检测报告扫描件/现场照片)
     */
    @PostMapping("/quality/upload-attachment")
    public ResponseEntity<Map<String, String>> uploadAttachment(@RequestParam("file") MultipartFile file) throws IOException {
        String fileName = traceabilityService.saveFile(file);
        Map<String, String> res = new HashMap<>();
        res.put("fileName", fileName);
        return ResponseEntity.ok(res);
    }

    /**
     * E. 获取质检历史记录列表 (支持状态筛选)
     */
    @GetMapping("/quality/list")
    public ResponseEntity<List<QualityCheck>> getQualityList(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(traceabilityService.getQualityChecksByStatus(status));
    }

    /**
     * F. 质检审核：发布报告至溯源档案
     */
    @PostMapping("/quality/{id}/audit")
    public ResponseEntity<String> auditQuality(
            @PathVariable Long id,
            @RequestParam String auditor,
            @RequestParam String action) {
        traceabilityService.auditQualityCheck(id, auditor, action);
        return ResponseEntity.ok("审核操作成功");
    }

    // ==================== 4. 异常与预警管理 ====================

    /**
     * 获取全量预警列表
     */
    @GetMapping("/warnings")
    public ResponseEntity<List<Warning>> getWarnings() {
        return ResponseEntity.ok(traceabilityService.getAllWarnings());
    }

    /**
     * 处理/标记预警 (简单快速处理)
     */
    @PostMapping("/warnings/{id}/handle")
    public ResponseEntity<String> handleWarning(@PathVariable Long id) {
        // 调用 Service 中的 handleWarning 方法
        traceabilityService.handleWarning(id);
        return ResponseEntity.ok("预警处理成功");
    }

    /**
     * 获取异常监控仪表盘 KPI 数据
     */
    @GetMapping("/warnings/dashboard")
    public ResponseEntity<Map<String, Object>> getWarningDashboard() {
        return ResponseEntity.ok(traceabilityService.getWarningDashboard());
    }

    /**
     * 闭环处理预警 (指派负责人、填写备注信息)
     */
    @PostMapping("/warnings/{id}/process")
    public ResponseEntity<String> processWarning(@PathVariable Long id, @RequestBody Map<String, String> data) {
        traceabilityService.processWarning(id, data);
        return ResponseEntity.ok("风险管控流程更新成功");
    }

    /**
     * 用户报错反馈提交
     */
    @PostMapping("/{productId}/feedback")
    public ResponseEntity<String> submitFeedback(@PathVariable String productId, @RequestBody Map<String, String> body) {
        traceabilityService.handleFeedback(productId, body.get("content"), body.get("user"));
        return ResponseEntity.ok("反馈已收到");
    }
}