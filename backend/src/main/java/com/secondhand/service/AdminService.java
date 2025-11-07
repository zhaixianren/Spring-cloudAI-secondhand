package com.secondhand.service;

import com.secondhand.entity.Goods;
import com.secondhand.entity.User;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 管理服务：商品审核、用户管理与统计。
 */
public interface AdminService {
	Map<String, Object> listPendingGoods(int current, int size);
	boolean approveGoods(Integer goodsId);
	boolean rejectGoods(Integer goodsId, String reason);
	boolean offShelfGoods(Integer goodsId, String reason);
	
	Map<String, Object> listAllGoods(int current, int size);
	boolean updateGoods(Integer goodsId, String title, String description, 
	                    java.math.BigDecimal price, java.math.BigDecimal originalPrice, Integer categoryId);
	boolean deleteImage(Integer imageId);

	Map<String, Object> listUsers(int current, int size, Byte status);
	boolean disableUser(Integer userId);

	Map<String, Object> stats(LocalDate start, LocalDate end);
}
