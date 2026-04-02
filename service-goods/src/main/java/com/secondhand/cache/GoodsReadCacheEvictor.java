package com.secondhand.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 商品列表/搜索/详情读缓存失效（与 {@code GoodsController} 中 cache:goods:* 键一致）。
 * 审核、拒绝、下架后必须清理，否则首页长时间看不到新过审商品。
 */
@Component
public class GoodsReadCacheEvictor {

    private static final Logger log = LoggerFactory.getLogger(GoodsReadCacheEvictor.class);

    private final StringRedisTemplate redisTemplate;

    public GoodsReadCacheEvictor(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 商品状态变更后：清列表与搜索缓存，并删该商品详情缓存。
     */
    public void evictAfterStatusOrCatalogChange(Integer goodsId) {
        try {
            deleteByPattern("cache:goods:list:*");
            deleteByPattern("cache:goods:search:*");
            deleteByPattern("cache:goods:list:*:lock");
            deleteByPattern("cache:goods:search:*:lock");
            if (goodsId != null) {
                redisTemplate.delete("cache:goods:detail:" + goodsId);
                redisTemplate.delete("cache:goods:detail:" + goodsId + ":lock");
            }
        } catch (Exception e) {
            log.warn("清理商品读缓存失败 goodsId={}: {}", goodsId, e.getMessage());
        }
    }

    private void deleteByPattern(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
