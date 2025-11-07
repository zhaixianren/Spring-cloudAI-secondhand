package com.secondhand.service.impl;

import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.User;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.TradeMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.AdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {
    private static final Logger log = LoggerFactory.getLogger(AdminServiceImpl.class);
	private final GoodsMapper goodsMapper;
	private final GoodsImageMapper goodsImageMapper;
	private final UserMapper userMapper;
	private final TradeMapper tradeMapper;

	public AdminServiceImpl(GoodsMapper goodsMapper, GoodsImageMapper goodsImageMapper, UserMapper userMapper, TradeMapper tradeMapper) {
		this.goodsMapper = goodsMapper;
		this.goodsImageMapper = goodsImageMapper;
		this.userMapper = userMapper;
		this.tradeMapper = tradeMapper;
	}

	@Override
	public Map<String, Object> listPendingGoods(int current, int size) {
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
    /** 审核通过商品（status=1）。 */
    @Transactional
    public boolean approveGoods(Integer goodsId) {
		Goods g = goodsMapper.selectById(goodsId);
		if (g == null) return false;
        boolean ok = goodsMapper.updateStatus(goodsId, (byte)1, "") > 0;
        if (ok) log.info("Approved goods {}", goodsId);
        return ok;
	}

	@Override
    /** 驳回商品（status=4），记录理由。 */
    @Transactional
    public boolean rejectGoods(Integer goodsId, String reason) {
		Goods g = goodsMapper.selectById(goodsId);
		if (g == null) return false;
        boolean ok = goodsMapper.updateStatus(goodsId, (byte)4, reason == null ? "" : reason) > 0;
        if (ok) log.info("Rejected goods {}, reason={}", goodsId, reason);
        return ok;
	}

	@Override
    /** 下架商品（status=3）。 */
    @Transactional
    public boolean offShelfGoods(Integer goodsId, String reason) {
		Goods g = goodsMapper.selectById(goodsId);
		if (g == null) return false;
        boolean ok = goodsMapper.updateStatus(goodsId, (byte)3, reason == null ? "" : reason) > 0;
        if (ok) log.info("Offshelf goods {}, reason={}", goodsId, reason);
        return ok;
	}

	@Override
	public Map<String, Object> listAllGoods(int current, int size) {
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
	public boolean updateGoods(Integer goodsId, String title, String description,
	                          java.math.BigDecimal price, java.math.BigDecimal originalPrice, Integer categoryId) {
		Goods g = goodsMapper.selectById(goodsId);
		if (g == null) return false;
		int result = goodsMapper.updateGoods(goodsId, title, description, price, originalPrice, categoryId);
		if (result > 0) {
			log.info("Updated goods {}, title={}", goodsId, title);
			return true;
		}
		return false;
	}

	@Override
	@Transactional
	public boolean deleteImage(Integer imageId) {
		GoodsImage img = goodsImageMapper.selectById(imageId);
		if (img == null) return false;
		int result = goodsImageMapper.deleteById(imageId);
		if (result > 0) {
			log.info("Deleted image {}, goodsId={}", imageId, img.getGoodsId());
			return true;
		}
		return false;
	}

	@Override
	public Map<String, Object> listUsers(int current, int size, Byte status) {
		int offset = (current - 1) * size;
		List<User> records;
		long total;
		if (status != null) {
			records = userMapper.selectByStatus(status);
			total = records.size(); // 简化实现，实际应该添加分页查询
		} else {
			records = userMapper.selectAll();
			total = records.size();
		}
		// 手动分页
		int start = offset;
		int end = Math.min(offset + size, records.size());
		if (start < records.size()) {
			records = records.subList(start, end);
		} else {
			records = List.of();
		}
		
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
		User u = userMapper.selectById(userId);
		if (u == null) return false;
		int result = userMapper.updateStatus(userId, (byte)0);
		if (result > 0) {
			log.info("Disabled user {}", userId);
			return true;
		}
		return false;
	}

	@Override
	public Map<String, Object> stats(LocalDate start, LocalDate end) {
		LocalDateTime s = start.atStartOfDay();
		LocalDateTime e = end.plusDays(1).atStartOfDay().minusNanos(1);
		Long completed = tradeMapper.countByStatusAndTime((byte)4, s, e);
		Long goodsTotal = goodsMapper.countByStatus((byte)1); // 在售商品数
		Long usersTotal = userMapper.countAll();
		Map<String, Object> map = new HashMap<>();
		map.put("completedTrades", completed == null ? 0 : completed);
		map.put("goodsTotal", goodsTotal == null ? 0 : goodsTotal);
		map.put("usersTotal", usersTotal == null ? 0 : usersTotal);
		return map;
	}
}
