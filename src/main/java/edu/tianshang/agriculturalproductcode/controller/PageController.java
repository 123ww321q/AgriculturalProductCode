package edu.tianshang.agriculturalproductcode.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    // 访问根路径 "/" 自动跳转到登录页
    @GetMapping("/")
    public String index() {
        return "redirect:/login.html";
    }
}