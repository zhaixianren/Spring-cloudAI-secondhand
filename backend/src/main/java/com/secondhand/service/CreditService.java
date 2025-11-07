package com.secondhand.service;

import java.util.Map;

/**
 * 信用分服务：定时计算与查询信用分快照/日志。
 */
public interface CreditService {
	/** 为所有用户重算信用分。 */
	void recomputeAll();
	/** 获取用户的当前信用分快照。 */
	Map<String, Object> getUserCredit(Integer userId);
	/** 分页获取用户信用分变动日志。 */
	Map<String, Object> getUserCreditLogs(Integer userId, int current, int size);
	/** 根据平均评分计算信用等级（极好、好、一般）。 */
	String getCreditLevelByRating(Integer userId);
}
