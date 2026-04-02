package com.secondhand.controller;

import com.secondhand.cache.GoodsReadCacheEvictor;
import com.secondhand.common.ApiResponse;
import com.secondhand.entity.Goods;
import com.secondhand.mapper.GoodsMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 内部接口：仅供服务间调用（由 service-user 的管理员接口转发）。
 * 不对外暴露在网关路由里，避免跨库外键/直连导致的管理链路断裂。
 */
@RestController
@RequestMapping("/internal/admin/goods")
public class InternalAdminGoodsController {

    private final GoodsMapper goodsMapper;
    private final GoodsReadCacheEvictor goodsReadCacheEvictor;

    public InternalAdminGoodsController(GoodsMapper goodsMapper, GoodsReadCacheEvictor goodsReadCacheEvictor) {
        this.goodsMapper = goodsMapper;
        this.goodsReadCacheEvictor = goodsReadCacheEvictor;
    }

    /**
     * 待审核商品列表：用于 service-user 管理台展示。
     * 注意：goods 数据在 service-goods 的库里，service-user 不应直接查本库 goods 表。
     */
    @GetMapping("/pending")
    public ApiResponse<Map<String, Object>> pending(@RequestParam(value = "page", defaultValue = "1") int page,
                                                      @RequestParam(value = "size", defaultValue = "10") int size) {
        int offset = (page - 1) * size;
        List<Goods> records = goodsMapper.selectPendingWithPage(offset, size);
        Long total = goodsMapper.countPending();
        long pages = (total + size - 1) / size;

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", page);
        result.put("pages", pages);
        return ApiResponse.success(result);
    }

    /**
     * 全部商品列表：用于 service-user 管理台展示。
     */
    @GetMapping("/all")
    public ApiResponse<Map<String, Object>> all(@RequestParam(value = "page", defaultValue = "1") int page,
                                                 @RequestParam(value = "size", defaultValue = "10") int size) {
        int offset = (page - 1) * size;
        List<Goods> records = goodsMapper.selectAllWithPage(offset, size);
        Long total = goodsMapper.countAll();
        long pages = (total + size - 1) / size;

        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", page);
        result.put("pages", pages);
        return ApiResponse.success(result);
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<Boolean> approve(@PathVariable("id") Integer goodsId) {
        boolean ok = goodsMapper.selectById(goodsId) != null
                && goodsMapper.updateStatus(goodsId, (byte) 1, "") > 0;
        if (ok) {
            goodsReadCacheEvictor.evictAfterStatusOrCatalogChange(goodsId);
        }
        return ApiResponse.success(ok);
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<Boolean> reject(@PathVariable("id") Integer goodsId,
                                       @RequestParam(value = "reason", required = false) String reason) {
        String r = reason == null ? "" : reason;
        boolean ok = goodsMapper.selectById(goodsId) != null
                && goodsMapper.updateStatus(goodsId, (byte) 4, r) > 0;
        if (ok) {
            goodsReadCacheEvictor.evictAfterStatusOrCatalogChange(goodsId);
        }
        return ApiResponse.success(ok);
    }

    @PostMapping("/{id}/offshelf")
    public ApiResponse<Boolean> offShelf(@PathVariable("id") Integer goodsId,
                                         @RequestParam(value = "reason", required = false) String reason) {
        String r = reason == null ? "" : reason;
        boolean ok = goodsMapper.selectById(goodsId) != null
                && goodsMapper.updateStatus(goodsId, (byte) 3, r) > 0;
        if (ok) {
            goodsReadCacheEvictor.evictAfterStatusOrCatalogChange(goodsId);
        }
        return ApiResponse.success(ok);
    }
}

