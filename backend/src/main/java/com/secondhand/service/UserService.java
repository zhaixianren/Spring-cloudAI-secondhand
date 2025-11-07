package com.secondhand.service;

import com.secondhand.entity.Trade;

import java.util.List;
import java.util.Map;

/**
 * 用户服务：资料操作与交易记录。
 */
public interface UserService {
	/** 获取用户资料关键字段。 */
	Map<String, Object> getProfile(Integer userId);
	/** 更新用户资料字段。 */
	boolean updateProfile(Integer userId, String nickname, String avatarUrl, String address);
	/** 分页获取交易记录（买家或卖家）。 */
	Map<String, Object> getTradeHistory(Integer userId, int current, int size);
}
