package com.secondhand.service.impl;

import com.secondhand.entity.UserAddress;
import com.secondhand.mapper.UserAddressMapper;
import com.secondhand.service.UserAddressService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserAddressServiceImpl implements UserAddressService {
    private final UserAddressMapper addressMapper;

    public UserAddressServiceImpl(UserAddressMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    @Override
    public List<Map<String, Object>> getUserAddresses(Integer userId) {
        List<UserAddress> addresses = addressMapper.selectByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (UserAddress address : addresses) {
            Map<String, Object> map = new HashMap<>();
            map.put("addressId", address.getAddressId());
            map.put("userId", address.getUserId());
            map.put("receiverName", address.getReceiverName());
            map.put("receiverPhone", address.getReceiverPhone());
            map.put("receiverAddress", address.getReceiverAddress());
            map.put("isDefault", address.getIsDefault() != null && address.getIsDefault() == 1);
            map.put("createTime", address.getCreateTime());
            map.put("updateTime", address.getUpdateTime());
            result.add(map);
        }
        return result;
    }

    @Override
    public Map<String, Object> getDefaultAddress(Integer userId) {
        UserAddress address = addressMapper.selectDefaultByUserId(userId);
        if (address == null) {
            return null;
        }
        Map<String, Object> map = new HashMap<>();
        map.put("addressId", address.getAddressId());
        map.put("userId", address.getUserId());
        map.put("receiverName", address.getReceiverName());
        map.put("receiverPhone", address.getReceiverPhone());
        map.put("receiverAddress", address.getReceiverAddress());
        map.put("isDefault", true);
        return map;
    }

    @Override
    @Transactional
    public Map<String, Object> addAddress(Integer userId, String receiverName, String receiverPhone,
                                           String receiverAddress, Boolean isDefault) {
        // 如果设置为默认地址，先清除其他默认地址
        if (isDefault != null && isDefault) {
            addressMapper.clearDefaultByUserId(userId);
        }

        UserAddress address = new UserAddress();
        address.setUserId(userId);
        address.setReceiverName(receiverName);
        address.setReceiverPhone(receiverPhone);
        address.setReceiverAddress(receiverAddress);
        address.setIsDefault(isDefault != null && isDefault ? (byte) 1 : (byte) 0);

        int result = addressMapper.insert(address);
        if (result <= 0) {
            throw new RuntimeException("添加地址失败");
        }

        Map<String, Object> response = new HashMap<>();
        response.put("addressId", address.getAddressId());
        response.put("receiverName", address.getReceiverName());
        response.put("receiverPhone", address.getReceiverPhone());
        response.put("receiverAddress", address.getReceiverAddress());
        response.put("isDefault", address.getIsDefault() == 1);
        return response;
    }

    @Override
    @Transactional
    public boolean updateAddress(Integer addressId, Integer userId, String receiverName,
                                String receiverPhone, String receiverAddress, Boolean isDefault) {
        UserAddress address = addressMapper.selectById(addressId);
        if (address == null) {
            throw new IllegalArgumentException("地址不存在");
        }
        if (!address.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权修改此地址");
        }

        // 如果设置为默认地址，先清除其他默认地址
        if (isDefault != null && isDefault) {
            addressMapper.clearDefaultByUserId(userId);
        }

        address.setReceiverName(receiverName);
        address.setReceiverPhone(receiverPhone);
        address.setReceiverAddress(receiverAddress);
        if (isDefault != null) {
            address.setIsDefault(isDefault ? (byte) 1 : (byte) 0);
        }

        int result = addressMapper.update(address);
        if (result > 0 && isDefault != null && isDefault) {
            addressMapper.setDefault(addressId);
        }
        return result > 0;
    }

    @Override
    @Transactional
    public boolean deleteAddress(Integer addressId, Integer userId) {
        UserAddress address = addressMapper.selectById(addressId);
        if (address == null) {
            throw new IllegalArgumentException("地址不存在");
        }
        if (!address.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权删除此地址");
        }

        int result = addressMapper.deleteById(addressId);
        return result > 0;
    }

    @Override
    @Transactional
    public boolean setDefaultAddress(Integer addressId, Integer userId) {
        UserAddress address = addressMapper.selectById(addressId);
        if (address == null) {
            throw new IllegalArgumentException("地址不存在");
        }
        if (!address.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权操作此地址");
        }

        // 先清除其他默认地址
        addressMapper.clearDefaultByUserId(userId);
        // 设置当前地址为默认
        int result = addressMapper.setDefault(addressId);
        return result > 0;
    }
}

