package edu.tianshang.agriculturalproductcode.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 获取项目根目录下的 uploads 文件夹的绝对路径
        String path = System.getProperty("user.dir") + File.separator + "uploads" + File.separator;

        // 将 /uploads/** 的网络请求映射到物理磁盘路径
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + path);
    }
}