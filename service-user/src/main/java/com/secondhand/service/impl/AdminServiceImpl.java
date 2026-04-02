package com.secondhand.service.impl;

import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.User;
import com.secondhand.client.GoodsAdminFeignClient;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.AdminService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private GoodsAdminFeignClient goodsAdminFeignClient;

    public AdminServiceImpl(GoodsMapper goodsMapper, GoodsImageMapper goodsImageMapper, UserMapper userMapper) {
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.userMapper = userMapper;
    }

    @Override
    public Map<String, Object> listPendingGoods(int current, int size) {
        // goods 数据在 service-goods 的库里，这里需要通过 Feign 拉取列表，避免查错库导致为空。
        if (goodsAdminFeignClient != null) {
            try {
                var resp = goodsAdminFeignClient.pending(current, size);
                if (resp != null && resp.getData() != null) {
                    return resp.getData();
                }
            } catch (Exception ignored) {
                // fall back to local mapper
            }
        }

        int offset = (current - 1) * size;
        List<Goods> records = goodsMapper.selectPendingWithPage(offset, size);
        Long total = goodsMapper.countPending();
        long pages = (total + size - 1) / size;
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    @Transactional
    public boolean approveGoods(Integer goodsId) {
        // 微服务拆分后：goods 数据在 service-goods 的库里，这里通过内部接口转发更新
        if (goodsAdminFeignClient != null) {
            try {
                var resp = goodsAdminFeignClient.approve(goodsId);
                return resp != null && Boolean.TRUE.equals(resp.getData());
            } catch (Exception ignored) {
                return false;
            }
        }
        return goodsMapper.selectById(goodsId) != null && goodsMapper.updateStatus(goodsId, (byte) 1, "") > 0;
    }

    @Override
    @Transactional
    public boolean rejectGoods(Integer goodsId, String reason) {
        if (goodsAdminFeignClient != null) {
            try {
                var resp = goodsAdminFeignClient.reject(goodsId, reason);
                return resp != null && Boolean.TRUE.equals(resp.getData());
            } catch (Exception ignored) {
                return false;
            }
        }
        return goodsMapper.selectById(goodsId) != null
                && goodsMapper.updateStatus(goodsId, (byte) 4, reason == null ? "" : reason) > 0;
    }

    @Override
    @Transactional
    public boolean offShelfGoods(Integer goodsId, String reason) {
        if (goodsAdminFeignClient != null) {
            try {
                var resp = goodsAdminFeignClient.offShelf(goodsId, reason);
                return resp != null && Boolean.TRUE.equals(resp.getData());
            } catch (Exception ignored) {
                return false;
            }
        }
        return goodsMapper.selectById(goodsId) != null
                && goodsMapper.updateStatus(goodsId, (byte) 3, reason == null ? "" : reason) > 0;
    }

    @Override
    public Map<String, Object> listAllGoods(int current, int size) {
        // goods 数据在 service-goods 的库里
        if (goodsAdminFeignClient != null) {
            try {
                var resp = goodsAdminFeignClient.all(current, size);
                if (resp != null && resp.getData() != null) {
                    return resp.getData();
                }
            } catch (Exception ignored) {
                // fall back to local mapper
            }
        }

        int offset = (current - 1) * size;
        List<Goods> records = goodsMapper.selectAllWithPage(offset, size);
        Long total = goodsMapper.countAll();
        long pages = (total + size - 1) / size;
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    @Transactional
    public boolean updateGoods(Integer goodsId, String title, String description, BigDecimal price, BigDecimal originalPrice, Integer categoryId) {
        return goodsMapper.selectById(goodsId) != null
                && goodsMapper.updateGoods(goodsId, title, description, price, originalPrice, categoryId) > 0;
    }

    @Override
    @Transactional
    public boolean deleteImage(Integer imageId) {
        GoodsImage img = goodsImageMapper.selectById(imageId);
        return img != null && goodsImageMapper.deleteById(imageId) > 0;
    }

    @Override
    public Map<String, Object> listUsers(int current, int size, Byte status) {
        int offset = (current - 1) * size;
        List<User> records = (status != null) ? userMapper.selectByStatus(status) : userMapper.selectAll();
        long total = records.size();
        int start = offset;
        int end = Math.min(offset + size, records.size());
        records = (start < records.size()) ? records.subList(start, end) : List.of();
        long pages = (total + size - 1) / size;
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    public boolean disableUser(Integer userId) {
        return userMapper.selectById(userId) != null && userMapper.updateStatus(userId, (byte) 0) > 0;
    }

    @Override
    public Map<String, Object> stats(LocalDate start, LocalDate end) {
        Map<String, Object> map = new HashMap<>();
        map.put("completedTrades", 0);
        map.put("goodsTotal", goodsMapper.countByStatus((byte) 1));
        map.put("usersTotal", userMapper.countAll());
        map.put("start", start);
        map.put("end", end);
        return map;
    }
}
