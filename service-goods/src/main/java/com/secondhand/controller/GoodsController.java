package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.client.CollectFeignClient;
import com.secondhand.config.AppProperties;
import com.secondhand.config.UploadPathResolver;
import com.secondhand.dto.GoodsDetailResponse;
import com.secondhand.dto.PublishGoodsRequest;
import com.secondhand.dto.PublishGoodsResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.secondhand.service.GoodsService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * 商品控制器：发布、上传图片、列表/搜索、详情。
 */
@RestController
@RequestMapping("/api/goods")
@Validated
@Slf4j
public class GoodsController {

    private final GoodsService goodsService;
    private final AppProperties appProperties;
    private final CollectFeignClient collectFeignClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String NULL_MARKER = "__NULL__";
    private static final Duration EMPTY_TTL = Duration.ofSeconds(45);
    private static final Duration LOCK_TTL = Duration.ofSeconds(8);

    public GoodsController(GoodsService goodsService, AppProperties appProperties, CollectFeignClient collectFeignClient,
                           StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.goodsService = goodsService;
        this.appProperties = appProperties;
        this.collectFeignClient = collectFeignClient;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    private String uploadDir() {
        return appProperties.getUploadDir();
    }

    /** 发布商品（初始状态：待审核 status=0）。 */
    @PostMapping("/publish")
    public ApiResponse<PublishGoodsResponse> publish(@RequestBody @Valid PublishGoodsRequest request, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        log.info("Goods publish request: uid={}, title={}, categoryId={}, price={}, originalPrice={}",
                uid, request.getTitle(), request.getCategoryId(), request.getPrice(), request.getOriginalPrice());
        if (uid == null) {
            return ApiResponse.error(401, "未登录");
        }
        try {
            Integer goodsId = goodsService.publish(
                    (Integer) uid,
                    request.getCategoryId(),
                    request.getTitle(),
                    request.getDescription(),
                    request.getPrice(),
                    Optional.ofNullable(request.getOriginalPrice()).orElse(BigDecimal.ZERO)
            );
            return ApiResponse.success("发布成功，待审核", new PublishGoodsResponse(goodsId));
        } catch (Exception e) {
            log.error("Goods publish failed: uid={}, categoryId={}, title={}, price={}, err={}",
                    uid, request.getCategoryId(), request.getTitle(), request.getPrice(), e.getMessage(), e);
            return ApiResponse.error(500, "发布失败: " + e.getMessage());
        }
    }

    /** 上传商品图片，仅支持 JPG/PNG。 */
    @PostMapping(value = "/upload-images", consumes = "multipart/form-data")
    public ApiResponse<List<String>> uploadImages(@RequestParam("goodsId") Integer goodsId,
                                                     @RequestParam("files") List<MultipartFile> files) throws IOException {
        if (files == null || files.isEmpty()) {
            return ApiResponse.error(400, "未选择文件");
        }

        String uploadDirConfig = uploadDir();
        Path dir;
        if (!Paths.get(uploadDirConfig).isAbsolute()) {
            dir = UploadPathResolver.resolveProjectUploadsDirectory(uploadDirConfig);
        } else {
            dir = Paths.get(uploadDirConfig).toAbsolutePath().normalize();
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        }

        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            String original = file.getOriginalFilename();
            String ext = StringUtils.getFilenameExtension(original);
            if (ext == null) ext = "";
            String lowerExt = ext.toLowerCase();
            if (!lowerExt.equals("jpg") && !lowerExt.equals("jpeg") && !lowerExt.equals("png")) {
                return ApiResponse.error(400, "仅支持 JPG/PNG 格式");
            }

            String filename = UUID.randomUUID() + "." + lowerExt;
            Path dest = dir.resolve(filename);

            file.transferTo(dest.toFile());

            String url = "/uploads/" + filename;
            urls.add(url);
        }

        goodsService.saveImages(goodsId, urls);
        return ApiResponse.success(urls);
    }

    /** 分页获取在售商品（status=1）。 */
    @GetMapping("/list")
    public ApiResponse<Map<String, Object>> list(@RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                   @RequestParam(value = "size", defaultValue = "10") @Min(1) int size,
                                                   @RequestParam(value = "categoryId", required = false) Integer categoryId) {
        String key = categoryId != null && categoryId > 0
                ? "cache:goods:list:cat:" + categoryId + ":" + page + ":" + size
                : "cache:goods:list:all:" + page + ":" + size;
        Map<String, Object> result = getOrLoadMapCache(
                key,
                () -> (categoryId != null && categoryId > 0)
                        ? goodsService.listOnSaleByCategory(categoryId, page, size)
                        : goodsService.listOnSale(page, size),
                Duration.ofSeconds(120),
                false
        );
        return ApiResponse.success(result);
    }

    /** 模糊搜索在售商品（标题/描述包含关键词）。 */
    @GetMapping("/search")
    public ApiResponse<Map<String, Object>> search(@RequestParam("keyword") String keyword,
                                                      @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                      @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
        String key = "cache:goods:search:" + keyword.trim().toLowerCase() + ":" + page + ":" + size;
        Map<String, Object> result = getOrLoadMapCache(
                key,
                () -> goodsService.searchOnSale(keyword, page, size),
                Duration.ofSeconds(90),
                false
        );
        return ApiResponse.success(result);
    }

    /** 获取商品详情与图片列表。 */
    @GetMapping("/{goodsId}")
    public ApiResponse<GoodsDetailResponse> detail(@PathVariable("goodsId") Integer goodsId, HttpSession session) {
        GoodsDetailResponse response = getOrLoadObjectCache(
                "cache:goods:detail:" + goodsId,
                () -> goodsService.detail(goodsId),
                Duration.ofSeconds(60),
                true,
                GoodsDetailResponse.class
        );
        if (response == null) {
            return ApiResponse.error(404, "商品不存在");
        }

        boolean collected = false;
        Object uid = session.getAttribute("USER_ID");
        if (uid != null) {
            ApiResponse<Boolean> resp = collectFeignClient.check(goodsId);
            collected = resp != null && resp.getData() != null && Boolean.TRUE.equals(resp.getData());
        }
        response.setIsCollected(collected);
        return ApiResponse.success(response);
    }

    private <T> T getOrLoadObjectCache(
            String cacheKey,
            Supplier<T> loader,
            Duration baseTtl,
            boolean supportNullCache,
            Class<T> clazz
    ) {
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                if (NULL_MARKER.equals(cached)) return null;
                return objectMapper.readValue(cached, clazz);
            }
            String lockKey = cacheKey + ":lock";
            Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", LOCK_TTL);
            if (Boolean.TRUE.equals(locked)) {
                try {
                    T loaded = loader.get();
                    if (loaded == null && supportNullCache) {
                        redisTemplate.opsForValue().set(cacheKey, NULL_MARKER, EMPTY_TTL);
                        return null;
                    }
                    if (loaded != null) {
                        redisTemplate.opsForValue().set(
                                cacheKey,
                                objectMapper.writeValueAsString(loaded),
                                withJitter(baseTtl)
                        );
                    }
                    return loaded;
                } finally {
                    redisTemplate.delete(lockKey);
                }
            }
            Thread.sleep(50);
            String retry = redisTemplate.opsForValue().get(cacheKey);
            if (retry != null) {
                if (NULL_MARKER.equals(retry)) return null;
                return objectMapper.readValue(retry, clazz);
            }
        } catch (Exception e) {
            log.warn("redis cache read/write failed key={}, err={}", cacheKey, e.getMessage());
        }
        return loader.get();
    }

    private Map<String, Object> getOrLoadMapCache(
            String cacheKey,
            Supplier<Map<String, Object>> loader,
            Duration baseTtl,
            boolean supportNullCache
    ) {
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                if (NULL_MARKER.equals(cached)) return null;
                return objectMapper.readValue(cached, new TypeReference<>() {});
            }
            String lockKey = cacheKey + ":lock";
            Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", LOCK_TTL);
            if (Boolean.TRUE.equals(locked)) {
                try {
                    Map<String, Object> loaded = loader.get();
                    if (loaded == null && supportNullCache) {
                        redisTemplate.opsForValue().set(cacheKey, NULL_MARKER, EMPTY_TTL);
                        return null;
                    }
                    if (loaded != null) {
                        redisTemplate.opsForValue().set(
                                cacheKey,
                                objectMapper.writeValueAsString(loaded),
                                withJitter(baseTtl)
                        );
                    }
                    return loaded;
                } finally {
                    redisTemplate.delete(lockKey);
                }
            }
            Thread.sleep(50);
            String retry = redisTemplate.opsForValue().get(cacheKey);
            if (retry != null) {
                if (NULL_MARKER.equals(retry)) return null;
                return objectMapper.readValue(retry, new TypeReference<>() {});
            }
        } catch (Exception e) {
            log.warn("redis cache read/write failed key={}, err={}", cacheKey, e.getMessage());
        }
        return loader.get();
    }

    private Duration withJitter(Duration base) {
        int jitterSec = ThreadLocalRandom.current().nextInt(15, 75);
        return base.plusSeconds(jitterSec);
    }

    /** 店铺页：按卖家查询在售商品（status=1）。 */
    @GetMapping("/user/{userId}/on-sale")
    public ApiResponse<List<Map<String, Object>>> onSaleByUser(@PathVariable("userId") Integer userId) {
        if (userId == null) return ApiResponse.error(400, "userId 不能为空");
        try {
            return ApiResponse.success(goodsService.listOnSaleByUser(userId));
        } catch (Exception e) {
            return ApiResponse.error(500, "查询失败: " + e.getMessage());
        }
    }
}

