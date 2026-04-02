package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.client.CreditFeignClient;
import com.secondhand.client.GoodsShopFeignClient;
import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.User;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.FollowService;
import com.secondhand.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shop")
public class UserShopController {

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;
    private final CreditFeignClient creditFeignClient;
    private final GoodsShopFeignClient goodsShopFeignClient;
    private final FollowService followService;
    private final CurrentUserResolver currentUserResolver;

    public UserShopController(GoodsMapper goodsMapper, GoodsImageMapper goodsImageMapper, UserMapper userMapper,
                               CreditFeignClient creditFeignClient,
                               GoodsShopFeignClient goodsShopFeignClient,
                               FollowService followService,
                               CurrentUserResolver currentUserResolver) {
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.userMapper = userMapper;
        this.creditFeignClient = creditFeignClient;
        this.goodsShopFeignClient = goodsShopFeignClient;
        this.followService = followService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/{userId}")
    public ApiResponse<Map<String, Object>> shop(@PathVariable("userId") Integer userId, HttpSession session, HttpServletRequest request) {
        try {
            // 最小可用：先不依赖 credit/follow 服务（后面用 Feign 补齐）
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("userId", userId);

            User seller = userMapper.selectById(userId);
            if (seller == null) {
                return ApiResponse.error(404, "用户不存在");
            }

            userInfo.put("nickname", seller.getNickname());
            userInfo.put("avatarUrl", seller.getAvatarUrl());
            userInfo.put("address", seller.getAddress());
            userInfo.put("createTime", seller.getCreateTime());
            userInfo.put("updateTime", seller.getUpdateTime());

            // 信用等级：通过 credit 服务查询 seller 的信用快照
            byte creditScore = 80;
            String creditLevel = "好";
            try {
                ApiResponse<Map<String, Object>> resp = creditFeignClient.getUserCredit(userId);
                Map<String, Object> creditInfo = resp != null ? resp.getData() : null;
                if (creditInfo != null) {
                    Object creditScoreObj = creditInfo.get("creditScore");
                    if (creditScoreObj instanceof Byte) {
                        creditScore = (Byte) creditScoreObj;
                    } else if (creditScoreObj instanceof Integer) {
                        creditScore = ((Integer) creditScoreObj).byteValue();
                    } else if (creditScoreObj != null) {
                        creditScore = Byte.valueOf(creditScoreObj.toString());
                    }
                    Object levelObj = creditInfo.get("creditLevel");
                    if (levelObj instanceof String) {
                        creditLevel = (String) levelObj;
                    }
                }
            } catch (Exception ignored) {
                // 查询失败则保留默认
            }

            userInfo.put("creditScore", creditScore);
            userInfo.put("creditLevel", creditLevel);

            Long followerCount = followService.getFollowerCount(userId);
            userInfo.put("followerCount", followerCount == null ? 0L : followerCount);

            Integer currentUserId = currentUserResolver.resolve(session, request);
            boolean isFollowing = currentUserId != null && followService.isFollowing(currentUserId, userId);
            userInfo.put("isFollowing", isFollowing);

            // 商品数据在 service-goods 库中，通过 Feign 拉取，避免查错库导致为空
            List<Map<String, Object>> goodsData = new ArrayList<>();
            try {
                ApiResponse<List<Map<String, Object>>> gr = goodsShopFeignClient.onSaleByUser(userId);
                List<Map<String, Object>> data = gr != null ? gr.getData() : null;
                if (data != null) {
                    goodsData = data;
                }
            } catch (Exception ignored) {
                // 降级：如果本地库恰好也有 goods（开发阶段），才用本地查询兜底
                List<Goods> goodsList = goodsMapper.selectOnSaleByUserId(userId);
                if (goodsList != null) {
                    for (Goods goods : goodsList) {
                        Map<String, Object> goodsMap = new HashMap<>();
                        goodsMap.put("goodsId", goods.getGoodsId());
                        goodsMap.put("title", goods.getTitle());
                        goodsMap.put("price", goods.getPrice());
                        goodsMap.put("originalPrice", goods.getOriginalPrice());
                        goodsMap.put("status", goods.getStatus());
                        goodsMap.put("viewCount", goods.getViewCount());
                        goodsMap.put("collectCount", goods.getCollectCount());
                        goodsMap.put("createTime", goods.getCreateTime());

                        List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goods.getGoodsId());
                        if (images != null && !images.isEmpty()) {
                            goodsMap.put("coverImage", images.get(0).getImageUrl());
                        }
                        goodsData.add(goodsMap);
                    }
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("user", userInfo);
            result.put("goods", goodsData);
            result.put("goodsCount", goodsData.size());
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "服务器内部错误: " + e.getMessage());
        }
    }
}

