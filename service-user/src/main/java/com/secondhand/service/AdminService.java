package com.secondhand.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public interface AdminService {
    Map<String, Object> listPendingGoods(int current, int size);

    boolean approveGoods(Integer goodsId);

    boolean rejectGoods(Integer goodsId, String reason);

    boolean offShelfGoods(Integer goodsId, String reason);

    Map<String, Object> listAllGoods(int current, int size);

    boolean updateGoods(Integer goodsId, String title, String description, BigDecimal price, BigDecimal originalPrice, Integer categoryId);

    boolean deleteImage(Integer imageId);

    Map<String, Object> listUsers(int current, int size, Byte status);

    boolean disableUser(Integer userId);

    Map<String, Object> stats(LocalDate start, LocalDate end);
}
