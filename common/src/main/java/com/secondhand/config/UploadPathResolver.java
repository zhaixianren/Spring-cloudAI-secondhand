package com.secondhand.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 将 {@code app.upload-dir} 解析为仓库根目录下的统一上传路径，避免各微服务因启动工作目录不同
 * 写到 {@code service-xxx/uploads} 导致静态资源互相不可见。
 */
public final class UploadPathResolver {

    private UploadPathResolver() {
    }

    /**
     * 解析为绝对目录：优先使用「多模块根」（存在 {@code pom.xml} 且同目录含 {@code frontend} 目录）下的 {@code uploadDirRelative}。
     */
    public static Path resolveProjectUploadsDirectory(String uploadDirRelative) throws IOException {
        if (uploadDirRelative == null || uploadDirRelative.isBlank()) {
            uploadDirRelative = "uploads";
        }
        Path root = findMultiModuleRoot();
        Path dir = (root != null ? root : Paths.get("").toAbsolutePath().normalize())
                .resolve(uploadDirRelative)
                .normalize();
        Files.createDirectories(dir);
        return dir;
    }

    /**
     * 从当前工作目录向上查找项目根（聚合 pom 所在目录，特征：根 pom + frontend 目录）。
     */
    public static Path findMultiModuleRoot() {
        Path p = Paths.get("").toAbsolutePath().normalize();
        for (int i = 0; i < 12 && p != null; i++) {
            if (Files.isRegularFile(p.resolve("pom.xml")) && Files.isDirectory(p.resolve("frontend"))) {
                return p;
            }
            p = p.getParent();
        }
        return null;
    }
}
