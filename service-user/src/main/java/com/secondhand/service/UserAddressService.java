package com.secondhand.service;

import java.util.List;
import java.util.Map;

public interface UserAddressService {
    List<Map<String, Object>> getUserAddresses(Integer userId);

    Map<String, Object> getDefaultAddress(Integer userId);

    Map<String, Object> addAddress(Integer userId, String receiverName, String receiverPhone,
                                      String receiverAddress, Boolean isDefault);

    boolean updateAddress(Integer addressId, Integer userId, String receiverName,
                           String receiverPhone, String receiverAddress, Boolean isDefault);

    boolean deleteAddress(Integer addressId, Integer userId);

    boolean setDefaultAddress(Integer addressId, Integer userId);
}

