package com.secondhand.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashSet;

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
        LinkedHashSet<String> locations = new LinkedHashSet<>();

        try {
            Path unified = UploadPathResolver.resolveProjectUploadsDirectory(uploadDir);
            addIfDir(locations, unified);
        } catch (IOException ignored) {
        }

        if (!Paths.get(uploadDir).isAbsolute()) {
            // uploadDir 用相对路径时，服务的“工作目录”不一定一致。
            // 兼容策略：把当前目录及其父目录链上的多处 uploads 目录都挂载为静态资源位置：
            // - <dir>/uploads
            Path currentDir = Paths.get("").toAbsolutePath().normalize();
            Path p = currentDir;
            for (int i = 0; i < 5 && p != null; i++) {
                addIfDir(locations, p.resolve(uploadDir));
                p = p.getParent();
            }
        } else {
            addIfDir(locations, Paths.get(uploadDir));
        }

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(locations.toArray(new String[0]))
                .setCachePeriod(0);
    }

    private static void addIfDir(LinkedHashSet<String> locations, Path p) {
        try {
            Path dir = p.toAbsolutePath().normalize();
            if (Files.exists(dir) && Files.isDirectory(dir)) {
                locations.add("file:" + dir.toString().replace("\\", "/") + "/");
            }
        } catch (Exception ignored) {
        }
    }
}

