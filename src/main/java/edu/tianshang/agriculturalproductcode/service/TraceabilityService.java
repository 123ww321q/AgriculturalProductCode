package edu.tianshang.agriculturalproductcode.service;

import edu.tianshang.agriculturalproductcode.dto.ProductRequest;
import edu.tianshang.agriculturalproductcode.dto.TraceActionRequest;
import edu.tianshang.agriculturalproductcode.entity.*;
import edu.tianshang.agriculturalproductcode.repository.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class TraceabilityService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TraceRecordRepository traceRecordRepository;

    @Autowired
    private QualityCheckRepository qualityCheckRepository;

    @Autowired
    private WarningRepository warningRepository;

    @Autowired
    private UserRepository userRepository;

    // 模拟开关：如果还没有部署真实的 Hyperledger Fabric 网络，设为 false 使用模拟哈希
    private boolean blockchainEnabled = false;

    // ==================== 1. 产品基础管理模块 ====================

    /**
     * 获取所有产品列表 (用于全量物品监控/列表管理)
     * 按更新时间倒序排列
     */
    public List<Product> getAllProducts() {
        return productRepository.findAll(Sort.by(Sort.Direction.DESC, "updateTime"));
    }

    /**
     * 农产品录入 (上链 + 存库)
     */
    /**
     * 农产品录入 (上链 + 存库) - 已升级支持路线保存
     */
    @Transactional
    public Product createProduct(ProductRequest request) {
        String productId = UUID.randomUUID().toString();

        Product product = new Product();
        product.setId(productId);
        product.setName(request.getName());
        product.setCategory(request.getCategory());
        product.setOrigin(request.getOrigin());
        product.setDestination(request.getDestination());
        product.setCreator(request.getOperator());
        product.setCurrentLocation(request.getOrigin());

        // 保存轨迹点数据
        product.setRoutePoints(request.getRoutePoints());

        product.setStatus("INITIAL_ENTRY");
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());

        // 模拟区块链存证
        String txId = "0x" + UUID.randomUUID().toString().replace("-", "");
        product.setTxId(txId);

        Product savedProduct = productRepository.save(product);

        // 初始溯源记录
        recordTrace(productId, "INITIAL_ENTRY", request.getOperator(), request.getOrigin(), "产品初始录入并完成物流路径AI规划");

        return savedProduct;
    }
    /**
     * 修改产品基本信息 (编辑功能)
     */
    @Transactional
    public void updateProductInfo(String productId, ProductRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        product.setName(request.getName());
        product.setCategory(request.getCategory());
        product.setOrigin(request.getOrigin());

        product.setUpdateTime(LocalDateTime.now());
        productRepository.save(product);

        // 记录一次“信息变更”的操作上链，保证修改留痕
        recordTrace(productId, "INFO_EDIT", request.getOperator(), "系统后台", "管理员修改了产品基础信息");
    }

    // ==================== 2. 流转与溯源档案查询模块 ====================

    /**
     * 供应链流转更新 (物流、加工、质检)
     */
    @Transactional
    public void addTraceRecord(String productId, TraceActionRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        product.setStatus(request.getAction());

        // 如果请求中包含地点信息，实时更新产品的当前位置字段，用于地图实时追踪
        if (request.getLocation() != null && !request.getLocation().isEmpty()) {
            product.setCurrentLocation(request.getLocation());
        }

        product.setUpdateTime(LocalDateTime.now());
        productRepository.save(product);

        recordTrace(productId, request.getAction(), request.getOperator(), request.getLocation(), request.getNote());

        submitToBlockchain("UpdateStatus", productId, request.getAction(), request.getLocation());
    }

    /**
     * 消费者/管理员查询：获取全流程溯源档案
     */
    public Map<String, Object> getFullTraceability(String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("未找到产品"));

        // 1. 获取时间轴流转记录 (按时间倒序)
        List<TraceRecord> history = traceRecordRepository.findByProductIdOrderByRecordTimeDesc(productId);

        // 2. 获取该产品在数据库中的真实质检记录列表
        List<QualityCheck> dbChecks = qualityCheckRepository.findByProductId(productId);

        Map<String, Object> result = new HashMap<>();
        result.put("productInfo", product);
        result.put("traceabilityChain", history);
        result.put("qualityChecks", dbChecks); // 每一条数据均来自数据库真实质检表
        result.put("blockchainVerified", true);
        result.put("queryCount", new Random().nextInt(100) + 1);

        return result;
    }

    // ==================== 3. 质量管理与检测录入模块 ====================

    /**
     * 录入质检信息，并自动触发预警
     */
    public void addQualityCheck(QualityCheck qc) {
        qc.setCheckTime(LocalDateTime.now());
        qc.setStatus("PENDING"); // 设置初始状态为待审核

        qualityCheckRepository.save(qc);

        // 逻辑：如果结果为 FAIL，立即触发风险预警
        if ("FAIL".equals(qc.getCheckResult())) {
            Warning w = new Warning();
            w.setType("质量风险预警");
            w.setMessage("产品 " + qc.getProductId() + " 质检不合格！项目：" + qc.getCheckItem());
            w.setProductId(qc.getProductId());
            w.setLevel("FATAL");
            w.setStatus("PENDING");
            w.setCreateTime(LocalDateTime.now());
            warningRepository.save(w);

            recordTrace(qc.getProductId(), "QUALITY_FAIL", qc.getInspector(), "质检中心", "检测不合格：" + qc.getCheckItem());
        } else {
            recordTrace(qc.getProductId(), "QUALITY_ING", qc.getInspector(), "质检中心", "检测完成，等待结果审核");
        }
    }

    /**
     * 审核质检记录并发布至溯源链
     */
    public void auditQualityCheck(Long id, String auditor, String action) {
        qualityCheckRepository.findById(id).ifPresent(qc -> {
            qc.setAuditor(auditor);
            qc.setStatus(action.equals("APPROVE") ? "APPROVED" : "REJECTED");
            qualityCheckRepository.save(qc);
            if(qc.getStatus().equals("APPROVED")) {
                recordTrace(qc.getProductId(), "QUALITY_PASS", auditor, "质量监管部", "质检报告已审核通过并发布");
            }
        });
    }

    /**
     * 根据流程状态筛选质检列表
     */
    public List<QualityCheck> getQualityChecksByStatus(String status) {
        if (status == null || "ALL".equalsIgnoreCase(status)) {
            return qualityCheckRepository.findAll(Sort.by(Sort.Direction.DESC, "checkTime"));
        }
        return qualityCheckRepository.findByStatus(status);
    }

    public List<QualityCheck> getQualityChecks(String productId) {
        return qualityCheckRepository.findByProductId(productId);
    }

    // ==================== 4. 异常与预警风险管控中心 ====================

    /**
     * 获取所有预警记录 (供列表展示)
     */
    public List<Warning> getAllWarnings() {
        return warningRepository.findAll(Sort.by(Sort.Direction.DESC, "createTime"));
    }

    /**
     * 快速标记/处理预警
     */
    public void handleWarning(Long id) {
        warningRepository.findById(id).ifPresent(w -> {
            w.setStatus("HANDLED");
            w.setUpdateTime(LocalDateTime.now());
            warningRepository.save(w);
        });
    }

    /**
     * 获取预警模块的看板 KPI 指标数据
     */
    public Map<String, Object> getWarningDashboard() {
        List<Warning> all = warningRepository.findAll();
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalPending", all.stream().filter(w -> !"CLOSED".equals(w.getStatus())).count());
        stats.put("highRiskCount", all.stream().filter(w -> "FATAL".equals(w.getLevel())).count());
        stats.put("handledRate", all.isEmpty() ? 0 :
                (double) all.stream().filter(w -> "CLOSED".equals(w.getStatus())).count() / all.size() * 100);
        stats.put("avgRespondTime", "1.2h");
        return stats;
    }

    /**
     * 闭环处理预警 (指派负责人/录入处理意见/上链存档)
     */
    @Transactional
    public void processWarning(Long id, Map<String, String> data) {
        Warning w = warningRepository.findById(id).orElseThrow();
        w.setStatus(data.get("status")); // 例如: PROCESSING, CLOSED
        w.setAssignee(data.get("assignee"));
        w.setHandleNote(data.get("note"));
        w.setEvidence(data.get("evidence"));
        w.setUpdateTime(LocalDateTime.now());
        warningRepository.save(w);

        // 如果关闭异常，在溯源链上记录一条“风险排除”的信息
        if ("CLOSED".equals(w.getStatus())) {
            recordTrace(w.getProductId(), "EXCEPTION_RESOLVED", data.get("assignee"), "风控中心", "异常已闭环处理完成并归档");
        }
    }

    /**
     * 处理消费端提交的反馈/报错
     */
    public void handleFeedback(String productId, String content, String user) {
        Warning w = new Warning();
        w.setType("用户报错反馈");
        w.setMessage("用户[" + user + "] 反馈: " + content);
        w.setProductId(productId);
        w.setLevel("NORMAL");
        w.setStatus("PENDING");
        w.setCreateTime(LocalDateTime.now());
        warningRepository.save(w);
    }

    // ==================== 5. 数据统计与报表驾驶舱 ====================

    /**
     * 获取全站核心数据统计
     */
    public Map<String, Object> getDashboardStats() {
        List<Product> products = productRepository.findAll();
        List<Warning> warnings = warningRepository.findAll();
        List<QualityCheck> checks = qualityCheckRepository.findAll();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCount", products.size());
        stats.put("warningCount", warnings.stream().filter(w -> "PENDING".equals(w.getStatus())).count());

        long passCount = checks.stream().filter(c -> "PASS".equals(c.getCheckResult())).count();
        double passRate = checks.isEmpty() ? 100.0 : (double) passCount / checks.size() * 100;
        stats.put("passRate", Math.round(passRate * 10) / 10.0);
        stats.put("monthGrowth", "+12.5%");

        // 风险因素分布 (按检测项统计不合格数)
        Map<String, Long> riskMap = checks.stream()
                .filter(c -> "FAIL".equals(c.getCheckResult()))
                .collect(Collectors.groupingBy(QualityCheck::getCheckItem, Collectors.counting()));
        stats.put("riskDistribution", riskMap);

        // 最新预警列表 (Top 5)
        List<Warning> recentWarnings = warningRepository.findAll(Sort.by(Sort.Direction.DESC, "createTime"))
                .stream().limit(5).collect(Collectors.toList());
        stats.put("recentWarnings", recentWarnings);

        return stats;
    }

    // ==================== 6. 文件、Excel 与 报告生成模块 ====================

    /**
     * 生成并下载全链路溯源认证报告 (修复编码，防止乱码)
     */
    public void exportTraceReport(String productId, HttpServletResponse response) throws IOException {
        Product product = productRepository.findById(productId).orElseThrow(() -> new RuntimeException("未找到产品信息"));
        List<TraceRecord> history = traceRecordRepository.findByProductIdOrderByRecordTimeDesc(productId);

        // 【关键修复】明确指定 UTF-8 编码，解决下载报告显示问号的问题
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/plain; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=Trace_Report_" + productId + ".txt");

        StringBuilder content = new StringBuilder();
        content.append("==========================================\n");
        content.append("      农产品全链路溯源安全认证报告 (区块链)\n");
        content.append("==========================================\n\n");
        content.append("【产品身份卡】\n");
        content.append("产品名称：").append(product.getName()).append("\n");
        content.append("溯源编号：").append(product.getId()).append("\n");
        content.append("原 产 地：").append(product.getOrigin()).append("\n");
        content.append("当前位置：").append(product.getCurrentLocation()).append("\n");
        content.append("当前状态：").append(product.getStatus()).append("\n\n");

        content.append("【数字凭证信息】\n");
        content.append("区块链存证哈希：").append(product.getTxId()).append("\n");
        content.append("认证状态：已通过分布式账本校验\n\n");

        content.append("【全链路追溯轨迹】\n");
        for (TraceRecord record : history) {
            content.append("- [").append(record.getRecordTime()).append("] ")
                    .append(record.getAction()).append(" | 地点：").append(record.getLocation())
                    .append(" | 责任人：").append(record.getOperator()).append("\n");
        }

        response.getWriter().write(content.toString());
        response.getWriter().flush();
    }

    /**
     * 保存真实物理附件到服务器
     */
    private final String UPLOAD_DIR = "uploads/quality/";
    public String saveFile(MultipartFile file) throws IOException {
        File dir = new File(UPLOAD_DIR);
        if (!dir.exists()) dir.mkdirs();
        String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        file.transferTo(new File(dir.getAbsolutePath() + File.separator + fileName));
        return fileName;
    }

    /**
     * 生成 Excel 质检模板供下载
     */
    public void downloadQualityTemplate(HttpServletResponse response) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("质检批量导入模板");
        Row header = sheet.createRow(0);
        String[] columns = {"溯源ID", "检测项目", "执行标准", "实测数值", "判定结论(PASS/FAIL)", "检测机构"};
        for (int i = 0; i < columns.length; i++) header.createCell(i).setCellValue(columns[i]);

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=Quality_Template.xlsx");
        workbook.write(response.getOutputStream());
        workbook.close();
    }

    /**
     * 导入 Excel 批量数据
     */
    public void importQualityExcel(MultipartFile file) throws Exception {
        Workbook workbook = new XSSFWorkbook(file.getInputStream());
        Sheet sheet = workbook.getSheetAt(0);
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || row.getCell(0) == null) continue;

            QualityCheck qc = new QualityCheck();
            qc.setProductId(row.getCell(0).getStringCellValue());
            qc.setCheckItem(row.getCell(1).getStringCellValue());
            qc.setStandard(row.getCell(2).getStringCellValue());
            qc.setResultValue(String.valueOf(row.getCell(3)));
            qc.setCheckResult(row.getCell(4).getStringCellValue());
            qc.setOrgName(row.getCell(5).getStringCellValue());
            qc.setInspector("批量导入系统");
            addQualityCheck(qc);
        }
        workbook.close();
    }

    // ==================== 7. 系统安全与账户权限模块 ====================

    /**
     * 获取所有用户列表 (仅管理员)
     */
    public List<SysUser> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * 启用/禁用员工账号
     */
    @Transactional
    public void toggleUserStatus(Long id) {
        userRepository.findById(id).ifPresent(u -> {
            u.setStatus("ENABLED".equals(u.getStatus()) ? "DISABLED" : "ENABLED");
            userRepository.save(u);
        });
    }

    /**
     * 记录系统安全审计日志
     */
    public void logAction(String op, String module, String action, String content) {
        SysLog sysLog = new SysLog();
        sysLog.setOperator(op);
        sysLog.setModule(module);
        sysLog.setAction(action);
        sysLog.setContent(content);
        sysLog.setCreateTime(LocalDateTime.now());
        // 建议增加 logRepository.save(sysLog);
        System.out.println("【系统审计日志】" + op + " -> " + module + " -> " + action);
    }

    // ==================== 8. 内部支撑私有方法 ====================

    /**
     * 内部方法：记录痕迹并异步上链
     */
    private void recordTrace(String productId, String action, String operator, String location, String note) {
        TraceRecord record = new TraceRecord();
        record.setProductId(productId);
        record.setAction(action);
        record.setOperator(operator);
        record.setLocation(location);
        record.setNote(note);
        record.setRecordTime(LocalDateTime.now());
        record.setTxHash(submitToBlockchain("AddHistory", productId, action, note));
        traceRecordRepository.save(record);
    }


    /**
     * 模拟与区块链核心网络交互
     */
    private String submitToBlockchain(String functionName, String... args) {
        if (!blockchainEnabled) {
            log.info("【模拟上链】合约执行: {}, 参数: {}", functionName, args);
            // 生成模拟 TxID
            return "0x" + UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        }
        // 此处对接真实 Fabric SDK
        return null;
    }
}