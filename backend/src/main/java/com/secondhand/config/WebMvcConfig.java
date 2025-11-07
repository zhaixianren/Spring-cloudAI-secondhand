package com.secondhand.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private AppProperties appProperties;

    @Override
    /**
     * 将本地上传目录映射为静态资源路径 /uploads/**
     */
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadDir = appProperties.getUploadDir();
        Path uploadPath;
        
        // 使用与GoodsController相同的路径解析逻辑
        if (!Paths.get(uploadDir).isAbsolute()) {
            Path currentDir = Paths.get("").toAbsolutePath();
            System.out.println("WebMvcConfig - 当前工作目录: " + currentDir);
            
            // 检查是否在backend目录中运行
            Path backendDir = currentDir.resolve("backend");
            if (Files.exists(backendDir) && Files.isDirectory(backendDir)) {
                uploadPath = backendDir.resolve(uploadDir).toAbsolutePath().normalize();
                System.out.println("WebMvcConfig - 使用backend目录下的uploads: " + uploadPath);
            } else {
                // 检查当前目录是否已经是backend目录（通过查找target或src目录判断）
                Path targetDir = currentDir.resolve("target");
                Path srcDir = currentDir.resolve("src");
                if (Files.exists(targetDir) || Files.exists(srcDir)) {
                    // 当前目录就是backend目录
                    uploadPath = currentDir.resolve(uploadDir).toAbsolutePath().normalize();
                    System.out.println("WebMvcConfig - 当前目录是backend，使用: " + uploadPath);
                } else {
                    // 使用当前目录下的uploads
                    uploadPath = currentDir.resolve(uploadDir).toAbsolutePath().normalize();
                    System.out.println("WebMvcConfig - 使用当前目录下的uploads: " + uploadPath);
                }
            }
        } else {
            uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            System.out.println("WebMvcConfig - 使用绝对路径: " + uploadPath);
        }
        
        String location = "file:" + uploadPath.toString().replace("\\", "/") + "/";
        System.out.println("配置静态资源映射: /uploads/** -> " + location);
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location)
                .setCachePeriod(0); // 开发环境不缓存
    }
}


