package com.secondhand.service.impl;

import com.secondhand.entity.Collect;
import com.secondhand.entity.Goods;
import com.secondhand.mapper.CollectMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.service.CollectService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CollectServiceImpl implements CollectService {
    private static final Logger log = LoggerFactory.getLogger(CollectServiceImpl.class);
    private final CollectMapper collectMapper;
    private final GoodsMapper goodsMapper;

    public CollectServiceImpl(CollectMapper collectMapper, GoodsMapper goodsMapper) {
        this.collectMapper = collectMapper;
        this.goodsMapper = goodsMapper;
    }

    @Override
    @Transactional
    public boolean collect(Integer userId, Integer goodsId) {
        // 检查是否已收藏
        Collect existing = collectMapper.selectByUserAndGoods(userId, goodsId);
        if (existing != null) {
            log.info("User {} already collected goods {}", userId, goodsId);
            return true; // 已收藏，返回成功
        }
        
        // 添加收藏
        Collect collect = new Collect();
        collect.setUserId(userId);
        collect.setGoodsId(goodsId);
        int result = collectMapper.insert(collect);
        
        if (result > 0) {
            // 增加商品收藏数
            goodsMapper.incrementCollectCount(goodsId);
            log.info("User {} collected goods {}", userId, goodsId);
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public boolean uncollect(Integer userId, Integer goodsId) {
        int result = collectMapper.deleteByUserAndGoods(userId, goodsId);
        if (result > 0) {
            // 减少商品收藏数
            goodsMapper.decrementCollectCount(goodsId);
            log.info("User {} uncollected goods {}", userId, goodsId);
            return true;
        }
        return false;
    }

    @Override
    public boolean isCollected(Integer userId, Integer goodsId) {
        Collect collect = collectMapper.selectByUserAndGoods(userId, goodsId);
        return collect != null;
    }

    @Override
    public Map<String, Object> listMyCollects(Integer userId, int current, int size) {
        int offset = (current - 1) * size;
        List<Collect> collects = collectMapper.selectByUserIdWithPage(userId, offset, size);
        Long total = collectMapper.countByUserId(userId);
        long pages = (total + size - 1) / size;
        
        // 为每个收藏加载商品信息
        List<Map<String, Object>> collectGoods = new java.util.ArrayList<>();
        for (Collect collect : collects) {
            Goods goods = goodsMapper.selectById(collect.getGoodsId());
            if (goods != null) {
                Map<String, Object> item = new HashMap<>();
                item.put("collectId", collect.getCollectId());
                item.put("goodsId", goods.getGoodsId());
                item.put("title", goods.getTitle());
                item.put("price", goods.getPrice());
                item.put("originalPrice", goods.getOriginalPrice());
                item.put("status", goods.getStatus());
                item.put("viewCount", goods.getViewCount());
                item.put("collectCount", goods.getCollectCount());
                item.put("createTime", goods.getCreateTime());
                item.put("collectTime", collect.getCreateTime());
                collectGoods.add(item);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", collectGoods);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }
}





