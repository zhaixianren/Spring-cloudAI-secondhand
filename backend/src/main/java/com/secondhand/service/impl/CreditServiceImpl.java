package com.secondhand.service.impl;

import com.secondhand.entity.CreditLog;
import com.secondhand.entity.CreditScore;
import com.secondhand.entity.User;
import com.secondhand.mapper.CreditLogMapper;
import com.secondhand.mapper.CreditScoreMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.TradeMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.CreditService;
import com.secondhand.service.RatingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CreditServiceImpl implements CreditService {
	private final TradeMapper tradeMapper;
	private final OrderMapper orderMapper;
	private final CreditScoreMapper creditScoreMapper;
	private final CreditLogMapper creditLogMapper;
	private final UserMapper userMapper;
	private final RatingService ratingService;

	public CreditServiceImpl(TradeMapper tradeMapper, OrderMapper orderMapper, CreditScoreMapper creditScoreMapper, CreditLogMapper creditLogMapper, UserMapper userMapper, RatingService ratingService) {
		this.tradeMapper = tradeMapper;
		this.orderMapper = orderMapper;
		this.creditScoreMapper = creditScoreMapper;
		this.creditLogMapper = creditLogMapper;
		this.userMapper = userMapper;
		this.ratingService = ratingService;
	}

    /** 每日定时任务：为所有用户重算信用分。 */
    @Scheduled(cron = "0 0 2 * * *")
	public void scheduledRecompute() {
		recomputeAll();
	}

	@Override
	public void recomputeAll() {
		for (User user : userMapper.selectList()) {
			computeForUser(user.getUserId());
		}
	}

    /** 为单个用户计算并持久化信用分与日志。 */
    private void computeForUser(Integer userId) {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime threeMonthsAgo = now.minusMonths(3);
		
		// 基于订单数据计算完成率和纠纷率
		List<com.secondhand.entity.Order> buyerOrders = orderMapper.selectByBuyerId(userId);
		List<com.secondhand.entity.Order> sellerOrders = orderMapper.selectBySellerId(userId);
		
		// 合并所有订单（作为买家或卖家）
		List<com.secondhand.entity.Order> allOrders = new ArrayList<>();
		allOrders.addAll(buyerOrders);
		allOrders.addAll(sellerOrders);
		
		// 筛选最近3个月的订单
		List<com.secondhand.entity.Order> recentOrders = allOrders.stream()
			.filter(order -> order.getCreateTime() != null && 
				!order.getCreateTime().isBefore(threeMonthsAgo) && 
				!order.getCreateTime().isAfter(now))
			.collect(java.util.stream.Collectors.toList());
		
		long total = recentOrders.size();
		long completed = recentOrders.stream()
			.filter(order -> order.getOrderStatus() != null && order.getOrderStatus() == 3)
			.count();
		long cancelled = recentOrders.stream()
			.filter(order -> order.getOrderStatus() != null && order.getOrderStatus() == 4)
			.count();

		BigDecimal completionRate = (total == 0) ? BigDecimal.ZERO : 
			new BigDecimal(completed).multiply(BigDecimal.valueOf(100)).divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);
		BigDecimal disputeRate = (total == 0) ? BigDecimal.ZERO : 
			new BigDecimal(cancelled).multiply(BigDecimal.valueOf(100)).divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);

		int score;
		int base = 80;
		if (total < 5) {
			score = base + (int)completed * 2 - (int)cancelled * 5;
		} else {
			// 计算加权完成率
			LocalDateTime oneMonthAgo = now.minusMonths(1);
			LocalDateTime twoMonthsAgo = now.minusMonths(2);
			
			long t1 = recentOrders.stream()
				.filter(order -> order.getCreateTime() != null && 
					!order.getCreateTime().isBefore(oneMonthAgo) && 
					!order.getCreateTime().isAfter(now))
				.count();
			long c1 = recentOrders.stream()
				.filter(order -> order.getCreateTime() != null && 
					!order.getCreateTime().isBefore(oneMonthAgo) && 
					!order.getCreateTime().isAfter(now) &&
					order.getOrderStatus() != null && order.getOrderStatus() == 3)
				.count();
			
			long t2 = recentOrders.stream()
				.filter(order -> order.getCreateTime() != null && 
					!order.getCreateTime().isBefore(twoMonthsAgo) && 
					order.getCreateTime().isBefore(oneMonthAgo))
				.count();
			long c2 = recentOrders.stream()
				.filter(order -> order.getCreateTime() != null && 
					!order.getCreateTime().isBefore(twoMonthsAgo) && 
					order.getCreateTime().isBefore(oneMonthAgo) &&
					order.getOrderStatus() != null && order.getOrderStatus() == 3)
				.count();
			
			long t3 = recentOrders.stream()
				.filter(order -> order.getCreateTime() != null && 
					!order.getCreateTime().isBefore(threeMonthsAgo) && 
					order.getCreateTime().isBefore(twoMonthsAgo))
				.count();
			long c3 = recentOrders.stream()
				.filter(order -> order.getCreateTime() != null && 
					!order.getCreateTime().isBefore(threeMonthsAgo) && 
					order.getCreateTime().isBefore(twoMonthsAgo) &&
					order.getOrderStatus() != null && order.getOrderStatus() == 3)
				.count();
			
			double r1 = (t1 == 0) ? 0 : (double)c1 / t1;
			double r2 = (t2 == 0) ? 0 : (double)c2 / t2;
			double r3 = (t3 == 0) ? 0 : (double)c3 / t3;
			double weighted = r1 * 0.4 + r2 * 0.3 + r3 * 0.3;
			score = (int)Math.round(80 + weighted * 20 - (disputeRate.doubleValue() / 100.0) * 20);
		}
		if (score > 100) score = 100;
		if (score < 0) score = 0;

		CreditScore cs = creditScoreMapper.selectByUserId(userId);
		int prev = cs == null ? 80 : cs.getCreditScore();
		int delta = score - prev;
		if (cs == null) {
			cs = new CreditScore();
			cs.setUserId(userId);
			cs.setCreditScore((byte)score);
			cs.setCompletionRate(completionRate);
			cs.setDisputeRate(disputeRate);
			creditScoreMapper.insert(cs);
		} else {
			cs.setCreditScore((byte)score);
			cs.setCompletionRate(completionRate);
			cs.setDisputeRate(disputeRate);
			creditScoreMapper.update(cs);
		}
		if (delta != 0) {
			CreditLog log = new CreditLog();
			log.setUserId(userId);
			log.setScoreChange((byte)delta);
			log.setReason((delta > 0 ? "信用提升" : "信用降低") + delta + "分");
			log.setOperatorId(0);
			creditLogMapper.insert(log);
		}
	}

	@Override
	public Map<String, Object> getUserCredit(Integer userId) {
		CreditScore cs = creditScoreMapper.selectByUserId(userId);
		Map<String, Object> map = new HashMap<>();
		if (cs != null) {
			// 安全转换：MyBatis可能返回Integer，需要转换为Byte
			Object creditScoreObj = cs.getCreditScore();
			Byte creditScore = null;
			if (creditScoreObj instanceof Byte) {
				creditScore = (Byte) creditScoreObj;
			} else if (creditScoreObj instanceof Integer) {
				creditScore = ((Integer) creditScoreObj).byteValue();
			} else if (creditScoreObj != null) {
				creditScore = Byte.valueOf(creditScoreObj.toString());
			}
			map.put("creditScore", creditScore);
			map.put("completionRate", cs.getCompletionRate());
			map.put("disputeRate", cs.getDisputeRate());
			map.put("lastUpdateTime", cs.getLastUpdateTime());
		} else {
			map.put("creditScore", (byte) 80);  // 明确使用byte类型
			map.put("completionRate", BigDecimal.ZERO);
			map.put("disputeRate", BigDecimal.ZERO);
			map.put("lastUpdateTime", null);
		}
		
		// 添加基于评分的信用等级
		String creditLevel = getCreditLevelByRating(userId);
		map.put("creditLevel", creditLevel);
		
		// 添加平均评分
		Double averageRating = ratingService.getAverageRatingBySellerId(userId);
		map.put("averageRating", averageRating);
		
		return map;
	}

	@Override
	public Map<String, Object> getUserCreditLogs(Integer userId, int current, int size) {
		int offset = (current - 1) * size;
		List<CreditLog> records = creditLogMapper.selectByUserId(userId, offset, size);
		Long total = creditLogMapper.countByUserId(userId);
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
	public String getCreditLevelByRating(Integer userId) {
		Double averageRating = ratingService.getAverageRatingBySellerId(userId);
		return ratingService.calculateCreditLevel(averageRating);
	}
}
