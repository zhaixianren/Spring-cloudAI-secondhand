package com.secondhand.service;

import java.util.List;
import java.util.Map;

public interface UserAddressService {
    /**
     * 获取用户的所有收货地址
     */
    List<Map<String, Object>> getUserAddresses(Integer userId);
    
    /**
     * 获取用户的默认收货地址
     */
    Map<String, Object> getDefaultAddress(Integer userId);
    
    /**
     * 添加收货地址
     */
    Map<String, Object> addAddress(Integer userId, String receiverName, String receiverPhone, 
                                   String receiverAddress, Boolean isDefault);
    
    /**
     * 更新收货地址
     */
    boolean updateAddress(Integer addressId, Integer userId, String receiverName, 
                         String receiverPhone, String receiverAddress, Boolean isDefault);
    
    /**
     * 删除收货地址
     */
    boolean deleteAddress(Integer addressId, Integer userId);
    
    /**
     * 设置默认地址
     */
    boolean setDefaultAddress(Integer addressId, Integer userId);
}

