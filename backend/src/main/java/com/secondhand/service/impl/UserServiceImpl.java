package com.secondhand.service.impl;

import com.secondhand.entity.Trade;
import com.secondhand.entity.User;
import com.secondhand.mapper.TradeMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {
	private final UserMapper userMapper;
	private final TradeMapper tradeMapper;
	private final OrderMapper orderMapper;
    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

	public UserServiceImpl(UserMapper userMapper, TradeMapper tradeMapper, OrderMapper orderMapper) {
		this.userMapper = userMapper;
		this.tradeMapper = tradeMapper;
		this.orderMapper = orderMapper;
	}

	@Override
	public Map<String, Object> getProfile(Integer userId) {
		User user = userMapper.selectById(userId);
		if (user == null) return null;
		Map<String, Object> map = new HashMap<>();
		map.put("userId", user.getUserId());
		map.put("phone", user.getPhone());
		map.put("nickname", user.getNickname());
		map.put("avatarUrl", user.getAvatarUrl());
		map.put("address", user.getAddress());
		map.put("role", user.getRole());
		map.put("status", user.getStatus());
		return map;
	}

	@Override
    /** 更新指定用户的昵称/头像/地址。 */
    @Transactional
    public boolean updateProfile(Integer userId, String nickname, String avatarUrl, String address) {
		User user = userMapper.selectById(userId);
		if (user == null) return false;
		int result = userMapper.updateProfile(userId, nickname, avatarUrl, address);
		if (result > 0) {
			log.info("Updated profile for user {}", userId);
			return true;
		}
		return false;
	}

	@Override
	public Map<String, Object> getTradeHistory(Integer userId, int current, int size) {
		// 基于订单数据返回交易记录
		List<com.secondhand.entity.Order> buyerOrders = orderMapper.selectByBuyerId(userId);
		List<com.secondhand.entity.Order> sellerOrders = orderMapper.selectBySellerId(userId);
		
		// 合并并排序
		List<Map<String, Object>> allOrders = new ArrayList<>();
		for (com.secondhand.entity.Order order : buyerOrders) {
			Map<String, Object> map = new HashMap<>();
			map.put("orderId", order.getOrderId());
			map.put("orderNo", order.getOrderNo());
			map.put("goodsId", order.getGoodsId());
			map.put("goodsTitle", order.getGoodsTitle());
			map.put("tradePrice", order.getGoodsPrice());
			map.put("tradeStatus", order.getOrderStatus());
			map.put("role", "buyer");
			map.put("createTime", order.getCreateTime());
			map.put("otherUserId", order.getSellerId());
			allOrders.add(map);
		}
		for (com.secondhand.entity.Order order : sellerOrders) {
			Map<String, Object> map = new HashMap<>();
			map.put("orderId", order.getOrderId());
			map.put("orderNo", order.getOrderNo());
			map.put("goodsId", order.getGoodsId());
			map.put("goodsTitle", order.getGoodsTitle());
			map.put("tradePrice", order.getGoodsPrice());
			map.put("tradeStatus", order.getOrderStatus());
			map.put("role", "seller");
			map.put("createTime", order.getCreateTime());
			map.put("otherUserId", order.getBuyerId());
			allOrders.add(map);
		}
		
		// 按创建时间倒序排序
		allOrders.sort((a, b) -> {
			java.time.LocalDateTime timeA = (java.time.LocalDateTime) a.get("createTime");
			java.time.LocalDateTime timeB = (java.time.LocalDateTime) b.get("createTime");
			if (timeA == null && timeB == null) return 0;
			if (timeA == null) return 1;
			if (timeB == null) return -1;
			return timeB.compareTo(timeA);
		});
		
		// 分页
		int offset = (current - 1) * size;
		int total = allOrders.size();
		int end = Math.min(offset + size, total);
		List<Map<String, Object>> records = offset < total ? allOrders.subList(offset, end) : new ArrayList<>();
		
		long pages = (total + size - 1) / size;
		
		Map<String, Object> result = new HashMap<>();
		result.put("records", records);
		result.put("total", (long) total);
		result.put("size", size);
		result.put("current", current);
		result.put("pages", pages);
		return result;
	}
}
