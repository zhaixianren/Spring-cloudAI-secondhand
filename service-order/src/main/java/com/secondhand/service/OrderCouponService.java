package com.secondhand.service;

import com.secondhand.mapper.CouponRecordMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderCouponService {
    private static final String KEY_STOCK = "coupon:weekend:stock";
    private static final String KEY_CLAIMED = "coupon:weekend:claimed";
    private static final String KEY_USED = "coupon:weekend:used";
    private static final int TOTAL = 100;

    private final StringRedisTemplate redisTemplate;
    private final CouponRecordMapper couponRecordMapper;
    private final DefaultRedisScript<Long> claimScript = new DefaultRedisScript<>();

    public OrderCouponService(StringRedisTemplate redisTemplate, CouponRecordMapper couponRecordMapper) {
        this.redisTemplate = redisTemplate;
        this.couponRecordMapper = couponRecordMapper;
        this.claimScript.setResultType(Long.class);
        this.claimScript.setScriptText(
                "if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return -1 end " +
                "local stock = tonumber(redis.call('GET', KEYS[1]) or '-1') " +
                "if stock < 0 then redis.call('SET', KEYS[1], ARGV[2]); stock = tonumber(ARGV[2]) end " +
                "if stock <= 0 then return 0 end " +
                "redis.call('DECR', KEYS[1]); " +
                "redis.call('SADD', KEYS[2], ARGV[1]); " +
                "return 1"
        );
    }

    public int claim(Integer userId) {
        // 先看数据库，避免 Redis 丢失后重复领券。
        if (couponRecordMapper.countByUserId(userId) > 0) {
            String uid = String.valueOf(userId);
            redisTemplate.opsForSet().add(KEY_CLAIMED, uid);
            Integer status = couponRecordMapper.selectStatusByUserId(userId);
            if (status != null && status == 2) {
                redisTemplate.opsForSet().add(KEY_USED, uid);
            }
            return -1;
        }
        Long result = redisTemplate.execute(
                claimScript,
                List.of(KEY_STOCK, KEY_CLAIMED),
                String.valueOf(userId),
                String.valueOf(TOTAL)
        );
        if (result == null) return -2;
        int r = result.intValue();
        if (r == 1) {
            try {
                int inserted = couponRecordMapper.insertClaimIfAbsent(userId);
                if (inserted <= 0) {
                    // 回滚 Redis 占位，避免 DB 已有记录导致库存被误扣。
                    redisTemplate.opsForValue().increment(KEY_STOCK);
                    redisTemplate.opsForSet().remove(KEY_CLAIMED, String.valueOf(userId));
                    return -1;
                }
            } catch (Exception e) {
                redisTemplate.opsForValue().increment(KEY_STOCK);
                redisTemplate.opsForSet().remove(KEY_CLAIMED, String.valueOf(userId));
                return -2;
            }
        }
        return r;
    }

    public boolean canApplyDiscount(Integer userId) {
        String uid = String.valueOf(userId);
        Boolean claimed = redisTemplate.opsForSet().isMember(KEY_CLAIMED, uid);
        Boolean used = redisTemplate.opsForSet().isMember(KEY_USED, uid);
        return Boolean.TRUE.equals(claimed) && !Boolean.TRUE.equals(used);
    }

    public void markUsed(Integer userId) {
        redisTemplate.opsForSet().add(KEY_USED, String.valueOf(userId));
    }

    public boolean markUsed(Integer userId, Integer orderId) {
        int updated = couponRecordMapper.markUsed(userId, orderId);
        if (updated > 0) {
            redisTemplate.opsForSet().add(KEY_USED, String.valueOf(userId));
            return true;
        }
        return false;
    }

    public long stock() {
        String s = redisTemplate.opsForValue().get(KEY_STOCK);
        if (s == null) {
            redisTemplate.opsForValue().setIfAbsent(KEY_STOCK, String.valueOf(TOTAL));
            return TOTAL;
        }
        try {
            return Long.parseLong(s);
        } catch (Exception e) {
            return 0L;
        }
    }

    public boolean claimed(Integer userId) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(KEY_CLAIMED, String.valueOf(userId)));
    }

    public boolean used(Integer userId) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(KEY_USED, String.valueOf(userId)));
    }
}

