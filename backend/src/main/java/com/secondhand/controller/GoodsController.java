package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.GoodsService;
import com.secondhand.service.CollectService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import com.secondhand.config.AppProperties;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 商品控制器：发布、上传图片、列表/搜索、详情。
 */
@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private final GoodsService goodsService;
    private final CollectService collectService;
    private final AppProperties appProperties;

    public GoodsController(GoodsService goodsService, CollectService collectService, AppProperties appProperties) {
        this.goodsService = goodsService;
        this.collectService = collectService;
        this.appProperties = appProperties;
    }

    private String uploadDir() { return appProperties.getUploadDir(); }

    /** 发布商品（初始状态：待审核 status=0）。 */
    @PostMapping("/publish")
    public ApiResponse<Map<String, Object>> publish(@RequestParam("title") @NotBlank String title,
                                                    @RequestParam("description") @NotBlank String description,
                                                    @RequestParam("categoryId") Integer categoryId,
                                                    @RequestParam("price") BigDecimal price,
                                                    @RequestParam(value = "originalPrice", required = false) BigDecimal originalPrice,
                                                    HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) {
            return ApiResponse.error(401, "未登录");
        }
        Integer goodsId = goodsService.publish((Integer) uid, categoryId, title, description, price, Optional.ofNullable(originalPrice).orElse(BigDecimal.ZERO));
        Map<String, Object> resp = new HashMap<>();
        resp.put("goodsId", goodsId);
        return ApiResponse.success("发布成功，待审核", resp);
    }

    /** 上传商品图片，仅支持 JPG/PNG。 */
    @PostMapping(value = "/upload-images", consumes = "multipart/form-data")
    public ApiResponse<List<String>> uploadImages(@RequestParam("goodsId") Integer goodsId,
                                                  @RequestParam("files") List<MultipartFile> files) throws IOException {
        System.out.println("========================================");
        System.out.println("收到图片上传请求");
        System.out.println("Content-Type: multipart/form-data");
        System.out.println("goodsId=" + goodsId);
        System.out.println("files参数: " + (files != null ? "不为空" : "为空"));
        System.out.println("文件数量=" + (files != null ? files.size() : 0));
        
        if (files == null || files.isEmpty()) {
            System.err.println("错误：文件列表为空或未提供");
            return ApiResponse.error(400, "未选择文件");
        }
        
        // 检查每个文件是否为空
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            System.out.println("文件 " + (i + 1) + ":");
            System.out.println("  - 原始文件名: " + (file.getOriginalFilename() != null ? file.getOriginalFilename() : "null"));
            System.out.println("  - 文件大小: " + file.getSize() + " bytes");
            System.out.println("  - Content-Type: " + file.getContentType());
            System.out.println("  - 是否为空: " + file.isEmpty());
            
            if (file.isEmpty()) {
                System.err.println("警告：文件 " + (i + 1) + " 为空");
            }
        }
        
        // 获取正确的上传目录路径
        String uploadDirConfig = uploadDir();
        Path dir;
        
        // 尝试多种方式确定上传目录
        if (!Paths.get(uploadDirConfig).isAbsolute()) {
            // 方式1：从当前工作目录查找
            Path currentDir = Paths.get("").toAbsolutePath();
            System.out.println("当前工作目录: " + currentDir);
            
            // 检查是否在backend目录中运行
            Path backendDir = currentDir.resolve("backend");
            if (Files.exists(backendDir) && Files.isDirectory(backendDir)) {
                dir = backendDir.resolve(uploadDirConfig).toAbsolutePath().normalize();
                System.out.println("使用backend目录下的uploads: " + dir);
            } else {
                // 检查当前目录是否已经是backend目录（通过查找target或src目录判断）
                Path targetDir = currentDir.resolve("target");
                Path srcDir = currentDir.resolve("src");
                if (Files.exists(targetDir) || Files.exists(srcDir)) {
                    // 当前目录就是backend目录
                    dir = currentDir.resolve(uploadDirConfig).toAbsolutePath().normalize();
                    System.out.println("当前目录是backend，使用: " + dir);
                } else {
                    // 使用当前目录下的uploads
                    dir = currentDir.resolve(uploadDirConfig).toAbsolutePath().normalize();
                    System.out.println("使用当前目录下的uploads: " + dir);
                }
            }
        } else {
            dir = Paths.get(uploadDirConfig).toAbsolutePath().normalize();
            System.out.println("使用绝对路径: " + dir);
        }
        
        // 确保目录存在
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
            System.out.println("创建上传目录: " + dir);
        } else {
            System.out.println("上传目录已存在: " + dir);
        }
        
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            String original = file.getOriginalFilename();
            System.out.println("处理文件: " + original + ", 大小: " + file.getSize() + " bytes");
            
            String ext = StringUtils.getFilenameExtension(original);
            if (ext == null) ext = "";
            String lowerExt = ext.toLowerCase();
            if (!lowerExt.equals("jpg") && !lowerExt.equals("jpeg") && !lowerExt.equals("png")) {
                System.out.println("文件格式不支持: " + lowerExt);
                return ApiResponse.error(400, "仅支持 JPG/PNG 格式");
            }
            
            String filename = UUID.randomUUID() + "." + lowerExt;
            Path dest = dir.resolve(filename);
            System.out.println("保存文件到: " + dest);
            
            // 保存文件
            file.transferTo(dest.toFile());
            
            // 验证文件是否保存成功
            if (Files.exists(dest)) {
                long fileSize = Files.size(dest);
                System.out.println("文件保存成功: " + dest + ", 大小: " + fileSize + " bytes");
            } else {
                System.err.println("警告：文件保存失败，文件不存在: " + dest);
            }
            
            String url = "/uploads/" + filename;
            urls.add(url);
            System.out.println("生成URL: " + url);
        }
        
        goodsService.saveImages(goodsId, urls);
        System.out.println("图片URL已保存到数据库，商品ID: " + goodsId);
        System.out.println("========================================");
        return ApiResponse.success(urls);
    }

    /** 分页获取在售商品（status=1）。 */
    @GetMapping("/list")
    public ApiResponse<Map<String, Object>> list(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                          @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
                                          @RequestParam(value = "categoryId", required = false) Integer categoryId) {
        System.out.println("========================================");
        System.out.println("收到商品列表请求: page=" + page + ", size=" + size + ", categoryId=" + categoryId);
        System.out.println("请求时间: " + new java.util.Date());
        Map<String, Object> result;
        if (categoryId != null && categoryId > 0) {
            result = goodsService.listOnSaleByCategory(categoryId, page, size);
        } else {
            result = goodsService.listOnSale(page, size);
        }
        System.out.println("返回商品数量: " + ((List<?>)result.get("records")).size() + ", 总数: " + result.get("total"));
        System.out.println("========================================");
        return ApiResponse.success(result);
    }

    /** 模糊搜索在售商品（标题/描述包含关键词）。 */
    @GetMapping("/search")
    public ApiResponse<Map<String, Object>> search(@RequestParam("keyword") String keyword,
                                            @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                            @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
        System.out.println("收到搜索请求: keyword=" + keyword + ", page=" + page);
        Map<String, Object> result = goodsService.searchOnSale(keyword, page, size);
        return ApiResponse.success(result);
    }

    /** 获取商品详情与图片列表。 */
    @GetMapping("/{goodsId}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable("goodsId") Integer goodsId, HttpSession session) {
        System.out.println("========================================");
        System.out.println("收到商品详情请求: goodsId=" + goodsId);
        System.out.println("请求时间: " + new java.util.Date());
        try {
            Map<String, Object> map = goodsService.detail(goodsId);
            if (map == null) {
                System.out.println("商品不存在: goodsId=" + goodsId);
                System.out.println("========================================");
                return ApiResponse.error(404, "商品不存在");
            }
        System.out.println("商品详情查询成功");
        // goods 现在是 Map 类型，不是 Goods 对象
        Object goodsObj = map.get("goods");
        if (goodsObj instanceof Map) {
            Map<?, ?> goodsMap = (Map<?, ?>) goodsObj;
            System.out.println("商品标题: " + goodsMap.get("title"));
        } else if (goodsObj instanceof com.secondhand.entity.Goods) {
            System.out.println("商品标题: " + ((com.secondhand.entity.Goods)goodsObj).getTitle());
        }
        System.out.println("图片数量: " + ((java.util.List<?>)map.get("images")).size());
        System.out.println("卖家信息: " + (map.get("seller") != null ? "存在" : "不存在"));
        
        // 检查当前用户是否已收藏该商品
        Object uid = session.getAttribute("USER_ID");
        boolean collected = false;
        if (uid != null) {
            collected = collectService.isCollected((Integer) uid, goodsId);
            System.out.println("用户是否已收藏: " + collected);
        }
        map.put("isCollected", collected);
        
        System.out.println("========================================");
        return ApiResponse.success(map);
        } catch (Exception e) {
            System.err.println("获取商品详情异常: " + e.getMessage());
            e.printStackTrace();
            System.out.println("========================================");
            return ApiResponse.error(500, "获取商品详情失败: " + e.getMessage());
        }
    }
}


