package com.secondhand.service;

import java.util.Map;

public interface CollectService {
    boolean collect(Integer userId, Integer goodsId);

    boolean uncollect(Integer userId, Integer goodsId);

    boolean isCollected(Integer userId, Integer goodsId);

    Map<String, Object> listMyCollects(Integer userId, int current, int size);
}

