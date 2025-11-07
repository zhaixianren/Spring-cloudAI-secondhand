package com.secondhand.service.impl;

import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.User;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.GoodsService;
import com.secondhand.service.CreditService;
import com.secondhand.service.FollowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GoodsServiceImpl implements GoodsService {
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;
    private final CreditService creditService;
    private final FollowService followService;
    private static final Logger log = LoggerFactory.getLogger(GoodsServiceImpl.class);

    public GoodsServiceImpl(GoodsMapper goodsMapper, GoodsImageMapper goodsImageMapper, UserMapper userMapper,
                           CreditService creditService, FollowService followService) {
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.userMapper = userMapper;
        this.creditService = creditService;
        this.followService = followService;
    }

    @Override
    /** 创建一条待审核的商品记录。 */
    @Transactional
    public Integer publish(Integer userId, Integer categoryId, String title, String description, BigDecimal price, BigDecimal originalPrice) {
        Goods goods = new Goods();
        goods.setUserId(userId);
        goods.setCategoryId(categoryId);
        goods.setTitle(title);
        goods.setDescription(description);
        goods.setPrice(price);
        goods.setOriginalPrice(originalPrice == null ? BigDecimal.ZERO : originalPrice);
        goods.setStatus((byte)0);
        goodsMapper.insert(goods);
        log.info("Goods published wait for audit, id={}, userId={}", goods.getGoodsId(), userId);
        return goods.getGoodsId();
    }

    @Override
    /** 为指定商品保存图片元数据。 */
    @Transactional
    public List<GoodsImage> saveImages(Integer goodsId, List<String> urls) {
        byte sort = 0;
        java.util.ArrayList<GoodsImage> saved = new java.util.ArrayList<>();
        for (String u : urls) {
            GoodsImage gi = new GoodsImage();
            gi.setGoodsId(goodsId);
            gi.setImageUrl(u);
            gi.setSortOrder(sort++);
            saved.add(gi);
        }
        for (GoodsImage gi : saved) {
            goodsImageMapper.insert(gi);
        }
        log.info("Saved {} images for goods {}", saved.size(), goodsId);
        return saved;
    }

    @Override
    public Map<String, Object> listOnSale(int current, int size) {
        int offset = (current - 1) * size;
        List<Goods> records = goodsMapper.selectByStatusWithPage((byte)1, offset, size);
        Long total = goodsMapper.countByStatus((byte)1);
        long pages = (total + size - 1) / size;
        
        Map<String, Object> result = new HashMap<>();
        // 为每个商品添加图片列表
        List<Map<String, Object>> goodsWithImages = new java.util.ArrayList<>();
        for (Goods goods : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("goodsId", goods.getGoodsId());
            item.put("userId", goods.getUserId());
            item.put("categoryId", goods.getCategoryId());
            item.put("title", goods.getTitle());
            item.put("description", goods.getDescription());
            item.put("price", goods.getPrice());
            item.put("originalPrice", goods.getOriginalPrice());
            item.put("status", goods.getStatus());
            item.put("viewCount", goods.getViewCount());
            item.put("collectCount", goods.getCollectCount());
            item.put("createTime", goods.getCreateTime());
            
            // 加载商品图片
            List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goods.getGoodsId());
            // 将图片列表转换为Map，确保JSON序列化正确
            List<Map<String, Object>> imageList = new java.util.ArrayList<>();
            if (images != null && !images.isEmpty()) {
                for (GoodsImage img : images) {
                    Map<String, Object> imgMap = new HashMap<>();
                    imgMap.put("imageId", img.getImageId());
                    imgMap.put("goodsId", img.getGoodsId());
                    imgMap.put("imageUrl", img.getImageUrl());
                    imgMap.put("sortOrder", img.getSortOrder());
                    imageList.add(imgMap);
                }
            }
            item.put("images", imageList);
            goodsWithImages.add(item);
        }
        result.put("records", goodsWithImages);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    public Map<String, Object> listOnSaleByCategory(Integer categoryId, int current, int size) {
        int offset = (current - 1) * size;
        List<Goods> records = goodsMapper.selectByStatusAndCategory((byte)1, categoryId, offset, size);
        Long total = goodsMapper.countByStatusAndCategory((byte)1, categoryId);
        long pages = (total + size - 1) / size;
        
        Map<String, Object> result = new HashMap<>();
        // 为每个商品添加图片列表
        List<Map<String, Object>> goodsWithImages = new java.util.ArrayList<>();
        for (Goods goods : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("goodsId", goods.getGoodsId());
            item.put("userId", goods.getUserId());
            item.put("categoryId", goods.getCategoryId());
            item.put("title", goods.getTitle());
            item.put("description", goods.getDescription());
            item.put("price", goods.getPrice());
            item.put("originalPrice", goods.getOriginalPrice());
            item.put("status", goods.getStatus());
            item.put("viewCount", goods.getViewCount());
            item.put("collectCount", goods.getCollectCount());
            item.put("createTime", goods.getCreateTime());
            
            // 加载商品图片
            List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goods.getGoodsId());
            // 将图片列表转换为Map，确保JSON序列化正确
            List<Map<String, Object>> imageList = new java.util.ArrayList<>();
            if (images != null && !images.isEmpty()) {
                for (GoodsImage img : images) {
                    Map<String, Object> imgMap = new HashMap<>();
                    imgMap.put("imageId", img.getImageId());
                    imgMap.put("goodsId", img.getGoodsId());
                    imgMap.put("imageUrl", img.getImageUrl());
                    imgMap.put("sortOrder", img.getSortOrder());
                    imageList.add(imgMap);
                }
            }
            item.put("images", imageList);
            goodsWithImages.add(item);
        }
        result.put("records", goodsWithImages);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    public Map<String, Object> searchOnSale(String keyword, int current, int size) {
        int offset = (current - 1) * size;
        List<Goods> records = goodsMapper.searchByKeyword((byte)1, keyword, offset, size);
        Long total = goodsMapper.countByKeyword((byte)1, keyword);
        long pages = (total + size - 1) / size;
        
        Map<String, Object> result = new HashMap<>();
        // 为每个商品添加图片列表
        List<Map<String, Object>> goodsWithImages = new java.util.ArrayList<>();
        for (Goods goods : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("goodsId", goods.getGoodsId());
            item.put("userId", goods.getUserId());
            item.put("categoryId", goods.getCategoryId());
            item.put("title", goods.getTitle());
            item.put("description", goods.getDescription());
            item.put("price", goods.getPrice());
            item.put("originalPrice", goods.getOriginalPrice());
            item.put("status", goods.getStatus());
            item.put("viewCount", goods.getViewCount());
            item.put("collectCount", goods.getCollectCount());
            item.put("createTime", goods.getCreateTime());
            
            // 加载商品图片
            List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goods.getGoodsId());
            // 将图片列表转换为Map，确保JSON序列化正确
            List<Map<String, Object>> imageList = new java.util.ArrayList<>();
            if (images != null && !images.isEmpty()) {
                for (GoodsImage img : images) {
                    Map<String, Object> imgMap = new HashMap<>();
                    imgMap.put("imageId", img.getImageId());
                    imgMap.put("goodsId", img.getGoodsId());
                    imgMap.put("imageUrl", img.getImageUrl());
                    imgMap.put("sortOrder", img.getSortOrder());
                    imageList.add(imgMap);
                }
            }
            item.put("images", imageList);
            goodsWithImages.add(item);
        }
        result.put("records", goodsWithImages);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    @Override
    public Map<String, Object> detail(Integer goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) return null;
        
        // 增加浏览量
        goodsMapper.incrementViewCount(goodsId);
        // 重新查询以获取更新后的浏览量
        goods = goodsMapper.selectById(goodsId);
        
        List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goodsId);
        
        // 获取卖家信息
        Map<String, Object> sellerInfo = null;
        if (goods.getUserId() != null) {
            User seller = userMapper.selectById(goods.getUserId());
            if (seller != null) {
                sellerInfo = new HashMap<>();
                sellerInfo.put("userId", seller.getUserId());
                sellerInfo.put("nickname", seller.getNickname());
                sellerInfo.put("phone", seller.getPhone());
                sellerInfo.put("avatarUrl", seller.getAvatarUrl());
                sellerInfo.put("address", seller.getAddress()); // 地址可作为城市
                sellerInfo.put("createTime", seller.getCreateTime()); // 注册时间
                sellerInfo.put("updateTime", seller.getUpdateTime()); // 上次浏览时间（update_time）
                
                // 获取信用评级
                Map<String, Object> creditInfo = creditService.getUserCredit(seller.getUserId());
                // 安全转换：creditScore可能是Byte或Integer
                Object creditScoreObj = creditInfo.get("creditScore");
                Byte creditScore = null;
                if (creditScoreObj instanceof Byte) {
                    creditScore = (Byte) creditScoreObj;
                } else if (creditScoreObj instanceof Integer) {
                    creditScore = ((Integer) creditScoreObj).byteValue();
                } else if (creditScoreObj != null) {
                    creditScore = Byte.valueOf(creditScoreObj.toString());
                }
                if (creditScore == null) creditScore = 80;
                
                // 根据平均评分确定信用等级（极好、好、一般）
                String creditLevel = creditService.getCreditLevelByRating(seller.getUserId());
                sellerInfo.put("creditScore", creditScore);
                sellerInfo.put("creditLevel", creditLevel);
                
                // 获取粉丝数
                Long followerCount = followService.getFollowerCount(seller.getUserId());
                sellerInfo.put("followerCount", followerCount != null ? followerCount : 0);
            }
        }
        
        // 将 Goods 对象转换为 Map，避免类型转换问题
        Map<String, Object> goodsMap = new HashMap<>();
        goodsMap.put("goodsId", goods.getGoodsId());
        goodsMap.put("userId", goods.getUserId());
        goodsMap.put("categoryId", goods.getCategoryId());
        goodsMap.put("title", goods.getTitle());
        goodsMap.put("description", goods.getDescription());
        goodsMap.put("price", goods.getPrice());
        goodsMap.put("originalPrice", goods.getOriginalPrice());
        // 安全处理 status 字段
        try {
            Object statusObj = goods.getStatus();
            if (statusObj instanceof Integer) {
                goodsMap.put("status", ((Integer) statusObj).byteValue());
            } else {
                goodsMap.put("status", statusObj);
            }
        } catch (Exception e) {
            // 如果getStatus失败，尝试通过反射获取
            try {
                java.lang.reflect.Field statusField = Goods.class.getDeclaredField("status");
                statusField.setAccessible(true);
                Object statusValue = statusField.get(goods);
                if (statusValue instanceof Integer) {
                    goodsMap.put("status", ((Integer) statusValue).byteValue());
                } else {
                    goodsMap.put("status", statusValue);
                }
            } catch (Exception ex) {
                goodsMap.put("status", null);
            }
        }
        goodsMap.put("auditReason", goods.getAuditReason());
        goodsMap.put("viewCount", goods.getViewCount());
        goodsMap.put("collectCount", goods.getCollectCount());
        goodsMap.put("createTime", goods.getCreateTime());
        goodsMap.put("updateTime", goods.getUpdateTime());
        
        Map<String, Object> map = new HashMap<>();
        map.put("goods", goodsMap);
        map.put("images", images);
        map.put("seller", sellerInfo);
        return map;
    }
}


