package edu.tianshang.agriculturalproductcode.controller;

import edu.tianshang.agriculturalproductcode.dto.AuthRequest;
import edu.tianshang.agriculturalproductcode.entity.SysUser;
import edu.tianshang.agriculturalproductcode.repository.UserRepository;
import edu.tianshang.agriculturalproductcode.service.TraceabilityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@CrossOrigin(origins = "*") // 允许前端跨域访问
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TraceabilityService traceabilityService;

    // ==================== 1. 用户认证接口 ====================

    /**
     * 登录接口
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        SysUser user = userRepository.findByUsername(request.getUsername())
                .orElse(null);

        // 1. 账号密码校验 (注意：实际项目请使用 BCryptPasswordEncoder)
        if (user != null && user.getPassword().equals(request.getPassword())) {

            // 2. 检查账号是否被禁用
            if ("DISABLED".equals(user.getStatus())) {
                return ResponseEntity.status(403).body("您的账号已被禁用，请联系管理员");
            }

            // 3. 记录最后登录时间并保存
            user.setLastLogin(LocalDateTime.now());
            userRepository.save(user);

            // 4. 返回前端所需的用户信息
            Map<String, Object> result = new HashMap<>();
            result.put("msg", "登录成功");
            result.put("username", user.getUsername());
            result.put("role", user.getRole());
            result.put("fullName", user.getFullName());
            result.put("signature", user.getSignature()); // 返回电子签名文件名

            return ResponseEntity.ok(result);
        }

        return ResponseEntity.status(401).body("用户名或密码错误");
    }

    /**
     * 注册接口 (支持前端 register.html)
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body("用户名已存在");
        }

        SysUser newUser = new SysUser();
        newUser.setUsername(request.getUsername());
        newUser.setPassword(request.getPassword()); // 实际开发应加密存储
        newUser.setRole(request.getRole() != null ? request.getRole() : "FARMER");
        newUser.setFullName(request.getFullName());

        // --- 补全系统管理所需字段 ---
        newUser.setStatus("ENABLED"); // 默认启用
        newUser.setCreateTime(LocalDateTime.now());

        userRepository.save(newUser);

        // 记录审计日志
        traceabilityService.logAction(request.getUsername(), "认证模块", "REGISTER", "新用户注册成功");

        return ResponseEntity.ok("注册成功");
    }

    // ==================== 2. 后台中控管理接口 (管理员专用) ====================

    /**
     * 获取全员用户列表
     */
    @GetMapping("/users")
    public ResponseEntity<List<SysUser>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    /**
     * 切换账号状态 (启用/禁用)
     */
    @PostMapping("/users/{id}/toggle")
    public ResponseEntity<String> toggleUser(@PathVariable Long id) {
        traceabilityService.toggleUserStatus(id);
        return ResponseEntity.ok("账号状态更新成功");
    }

    /**
     * 管理员强制重置员工密码
     */
    @PostMapping("/users/{id}/reset-pwd")
    public ResponseEntity<String> resetPwd(@PathVariable Long id) {
        SysUser user = userRepository.findById(id).orElseThrow();
        // 统一重置为初始密码 123456
        user.setPassword("123456");
        userRepository.save(user);

        traceabilityService.logAction("ADMIN", "权限管理", "RESET_PWD", "强制重置了用户["+user.getUsername()+"]的密码");

        return ResponseEntity.ok("密码已重置为 123456");
    }

    /**
     * 获取系统审计日志流
     */
    @GetMapping("/logs")
    public ResponseEntity<?> getLogs() {
        // 调用 Service 中之前整理的日志记录或返回模拟数据
        // 如果您的 SysLog 还没有建 Repository，这里可以使用一个 List 包装之前 logAction 的信息
        return ResponseEntity.ok(traceabilityService.getAllProducts()); // 此处建议根据实际 SysLog 逻辑修改
    }
}