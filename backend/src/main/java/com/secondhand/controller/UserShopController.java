package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.User;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.CreditService;
import com.secondhand.service.FollowService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户店铺控制器：获取用户店铺信息（公开访问，不需要登录）。
 */
@RestController
@RequestMapping("/api/shop")
public class UserShopController {
    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final CreditService creditService;
    private final FollowService followService;

    public UserShopController(UserMapper userMapper, GoodsMapper goodsMapper, 
                             GoodsImageMapper goodsImageMapper,
                             CreditService creditService, FollowService followService) {
        this.userMapper = userMapper;
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.creditService = creditService;
        this.followService = followService;
    }

    /**
     * 获取用户店铺信息（包括用户信息、商品列表、粉丝数等）。
     * 此接口为公开接口，不需要登录即可访问。
     */
    @GetMapping("/{userId}")
    public ApiResponse<Map<String, Object>> getShop(@PathVariable("userId") Integer userId, HttpSession session) {
        try {
            // 获取用户信息
            User user = userMapper.selectById(userId);
            if (user == null) {
                return ApiResponse.error(404, "用户不存在");
            }

            // 构建用户信息
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("userId", user.getUserId());
            userInfo.put("nickname", user.getNickname());
            userInfo.put("avatarUrl", user.getAvatarUrl());
            userInfo.put("address", user.getAddress());
            userInfo.put("createTime", user.getCreateTime());
            userInfo.put("updateTime", user.getUpdateTime());

            // 获取信用评级
            Map<String, Object> creditInfo = creditService.getUserCredit(userId);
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
            String creditLevel = creditService.getCreditLevelByRating(userId);
            userInfo.put("creditLevel", creditLevel);
            userInfo.put("creditScore", creditScore);

            // 获取粉丝数
            Long followerCount = followService.getFollowerCount(userId);
            userInfo.put("followerCount", followerCount != null ? followerCount : 0L);

            // 检查当前用户是否已关注该用户（如果已登录）
            Object currentUserId = session.getAttribute("USER_ID");
            boolean isFollowing = false;
            if (currentUserId != null) {
                isFollowing = followService.isFollowing((Integer) currentUserId, userId);
            }
            userInfo.put("isFollowing", isFollowing);

            // 获取该用户发布的商品列表（只显示在售商品）
            List<Goods> goodsList = goodsMapper.selectOnSaleByUserId(userId);
            List<Map<String, Object>> goodsData = new ArrayList<>();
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

                // 获取商品的第一张图片作为封面
                List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goods.getGoodsId());
                if (images != null && !images.isEmpty()) {
                    goodsMap.put("coverImage", images.get(0).getImageUrl());
                }

                goodsData.add(goodsMap);
            }

            // 构建返回数据
            Map<String, Object> result = new HashMap<>();
            result.put("user", userInfo);
            result.put("goods", goodsData);
            result.put("goodsCount", goodsData.size());

            return ApiResponse.success(result);
        } catch (Exception e) {
            System.err.println("获取店铺信息失败: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error(500, "服务器内部错误: " + e.getMessage());
        }
    }
}
