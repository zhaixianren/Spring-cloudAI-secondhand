package com.secondhand.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.secondhand.common.ApiResponse;
import com.secondhand.client.UserFeignClient;
import com.secondhand.dto.GoodsDetailResponse;
import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.client.CreditFeignClient;
import com.secondhand.client.FollowFeignClient;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.service.GoodsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements GoodsService {

    private final GoodsImageMapper goodsImageMapper;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private UserFeignClient userFeignClient;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private FollowFeignClient followFeignClient;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private CreditFeignClient creditFeignClient;

    public GoodsServiceImpl(GoodsImageMapper goodsImageMapper) {
        this.goodsImageMapper = goodsImageMapper;
    }

    @Override
    @Transactional
    public Integer publish(Integer userId, Integer categoryId, String title, String description,
                            BigDecimal price, BigDecimal originalPrice) {
        Goods goods = Goods.pendingPublish(userId, categoryId, title, description, price, originalPrice);
        save(goods);
        log.info("Goods published wait for audit, id={}, userId={}", goods.getGoodsId(), userId);
        return goods.getGoodsId();
    }

    @Override
    @Transactional
    public List<GoodsImage> saveImages(Integer goodsId, List<String> urls) {
        byte sort = 0;
        ArrayList<GoodsImage> saved = new ArrayList<>();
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
        return saved;
    }

    @Override
    public Map<String, Object> listOnSale(int current, int size) {
        int offset = (current - 1) * size;
        List<Goods> records = getBaseMapper().selectByStatusWithPage((byte) 1, offset, size);
        Long total = getBaseMapper().countByStatus((byte) 1);
        return buildPagedGoodsResult(records, total, current, size);
    }

    @Override
    public Map<String, Object> listOnSaleByCategory(Integer categoryId, int current, int size) {
        int offset = (current - 1) * size;
        List<Goods> records = getBaseMapper().selectByStatusAndCategory((byte) 1, categoryId, offset, size);
        Long total = getBaseMapper().countByStatusAndCategory((byte) 1, categoryId);
        return buildPagedGoodsResult(records, total, current, size);
    }

    @Override
    public Map<String, Object> searchOnSale(String keyword, int current, int size) {
        int offset = (current - 1) * size;
        List<Goods> records = getBaseMapper().searchByKeyword((byte) 1, keyword, offset, size);
        Long total = getBaseMapper().countByKeyword((byte) 1, keyword);
        return buildPagedGoodsResult(records, total, current, size);
    }

    private Map<String, Object> buildPagedGoodsResult(List<Goods> records, Long total, int current, int size) {
        long pages = (total + size - 1) / size;
        List<Map<String, Object>> goodsWithImages = new ArrayList<>();
        if (records != null) {
            for (Goods goods : records) {
                Map<String, Object> item = toGoodsListItemMap(goods);
                item.put("images", toImageMaps(goodsImageMapper.selectByGoodsId(goods.getGoodsId())));
                goodsWithImages.add(item);
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("records", goodsWithImages);
        result.put("total", total);
        result.put("size", size);
        result.put("current", current);
        result.put("pages", pages);
        return result;
    }

    private static Map<String, Object> toGoodsListItemMap(Goods goods) {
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
        return item;
    }

    private static List<Map<String, Object>> toImageMaps(List<GoodsImage> images) {
        List<Map<String, Object>> imageList = new ArrayList<>();
        if (images == null || images.isEmpty()) {
            return imageList;
        }
        for (GoodsImage img : images) {
            Map<String, Object> imgMap = new HashMap<>();
            imgMap.put("imageId", img.getImageId());
            imgMap.put("goodsId", img.getGoodsId());
            imgMap.put("imageUrl", img.getImageUrl());
            imgMap.put("sortOrder", img.getSortOrder());
            imageList.add(imgMap);
        }
        return imageList;
    }

    @Override
    public GoodsDetailResponse detail(Integer goodsId) {
        Goods goods = getById(goodsId);
        if (goods == null) return null;

        getBaseMapper().incrementViewCount(goodsId);
        goods = getById(goodsId);

        List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goodsId);

        GoodsDetailResponse.SellerInfo sellerInfo = null;
        if (goods.getUserId() != null) {
            Integer sellerId = goods.getUserId();
            Map<String, Object> seller = null;
            if (userFeignClient != null) {
                try {
                    ApiResponse<Map<String, Object>> resp = userFeignClient.publicProfile(sellerId);
                    seller = resp != null ? resp.getData() : null;
                } catch (Exception ignored) {
                    // 查询失败则不返回 seller 详情
                }
            }
            if (seller != null) {
                sellerInfo = new GoodsDetailResponse.SellerInfo();
                sellerInfo.setUserId(seller.get("userId") instanceof Number ? ((Number) seller.get("userId")).intValue() : sellerId);
                sellerInfo.setNickname((String) seller.get("nickname"));
                sellerInfo.setAvatarUrl((String) seller.get("avatarUrl"));

                // 信用等级：调用其它服务查询 seller 的信用快照
                Byte creditScore = 80;
                String creditLevel = "好";
                if (creditFeignClient != null) {
                    try {
                        ApiResponse<Map<String, Object>> resp = creditFeignClient.getUserCredit(sellerId);
                        Map<String, Object> creditInfo = resp != null ? resp.getData() : null;
                        if (creditInfo != null) {
                            Object creditScoreObj = creditInfo.get("creditScore");
                            if (creditScoreObj instanceof Byte) {
                                creditScore = (Byte) creditScoreObj;
                            } else if (creditScoreObj instanceof Integer) {
                                creditScore = ((Integer) creditScoreObj).byteValue();
                            } else if (creditScoreObj != null) {
                                try {
                                    creditScore = Byte.valueOf(creditScoreObj.toString());
                                } catch (Exception ignored) {
                                    creditScore = 80;
                                }
                            }
                            Object levelObj = creditInfo.get("creditLevel");
                            if (levelObj instanceof String) {
                                creditLevel = (String) levelObj;
                            }
                        }
                    } catch (Exception ignored) {
                        // 查询失败则保留默认
                    }
                }
                sellerInfo.setCreditScore(creditScore);
                sellerInfo.setCreditLevel(creditLevel);

                // 粉丝数：走 follow 服务（并透传 JWT，确保鉴权通过）
                long followerCount = 0L;
                if (followFeignClient != null) {
                    try {
                        ApiResponse<Long> fr = followFeignClient.getFollowerCount(sellerId);
                        if (fr != null && fr.getData() != null) {
                            followerCount = fr.getData();
                        }
                    } catch (Exception ignored) {
                        // 失败则保持默认 0
                    }
                }
                sellerInfo.setFollowerCount(followerCount);
            }
        }

        GoodsDetailResponse.GoodsInfo goodsInfo = new GoodsDetailResponse.GoodsInfo();
        goodsInfo.setGoodsId(goods.getGoodsId());
        goodsInfo.setUserId(goods.getUserId());
        goodsInfo.setCategoryId(goods.getCategoryId());
        goodsInfo.setTitle(goods.getTitle());
        goodsInfo.setDescription(goods.getDescription());
        goodsInfo.setPrice(goods.getPrice());
        goodsInfo.setOriginalPrice(goods.getOriginalPrice());
        goodsInfo.setStatus(goods.getStatus());
        goodsInfo.setAuditReason(goods.getAuditReason());
        goodsInfo.setViewCount(goods.getViewCount());
        goodsInfo.setCollectCount(goods.getCollectCount());
        goodsInfo.setCreateTime(goods.getCreateTime());
        goodsInfo.setUpdateTime(goods.getUpdateTime());

        GoodsDetailResponse response = new GoodsDetailResponse();
        response.setGoods(goodsInfo);
        response.setImages(images);
        response.setSeller(sellerInfo);
        return response;
    }

    @Override
    public List<Map<String, Object>> listOnSaleByUser(Integer userId) {
        List<Goods> records = getBaseMapper().selectOnSaleByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        if (records == null) return result;

        for (Goods goods : records) {
            Map<String, Object> item = toGoodsListItemMap(goods);
            List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goods.getGoodsId());
            if (images != null && !images.isEmpty()) {
                item.put("coverImage", images.get(0).getImageUrl());
            } else {
                item.put("coverImage", null);
            }
            result.add(item);
        }
        return result;
    }
}
