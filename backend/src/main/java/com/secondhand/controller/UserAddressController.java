package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.UserAddressService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/address")
public class UserAddressController {
    private final UserAddressService addressService;

    public UserAddressController(UserAddressService addressService) {
        this.addressService = addressService;
    }

    /**
     * 获取用户的所有收货地址
     */
    @GetMapping("/list")
    public ApiResponse<List<Map<String, Object>>> getUserAddresses(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            List<Map<String, Object>> addresses = addressService.getUserAddresses((Integer) userId);
            return ApiResponse.success(addresses);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取地址列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户的默认收货地址
     */
    @GetMapping("/default")
    public ApiResponse<Map<String, Object>> getDefaultAddress(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Map<String, Object> address = addressService.getDefaultAddress((Integer) userId);
            return ApiResponse.success(address);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取默认地址失败: " + e.getMessage());
        }
    }

    /**
     * 添加收货地址
     */
    @PostMapping("/add")
    public ApiResponse<Map<String, Object>> addAddress(
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "isDefault", required = false, defaultValue = "false") Boolean isDefault,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Map<String, Object> result = addressService.addAddress(
                    (Integer) userId, receiverName, receiverPhone, receiverAddress, isDefault);
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "添加地址失败: " + e.getMessage());
        }
    }

    /**
     * 更新收货地址
     */
    @PostMapping("/update")
    public ApiResponse<String> updateAddress(
            @RequestParam("addressId") Integer addressId,
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "isDefault", required = false) Boolean isDefault,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = addressService.updateAddress(
                    addressId, (Integer) userId, receiverName, receiverPhone, receiverAddress, isDefault);
            if (success) {
                return ApiResponse.success("更新地址成功");
            } else {
                return ApiResponse.error(500, "更新地址失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "更新地址失败: " + e.getMessage());
        }
    }

    /**
     * 删除收货地址
     */
    @PostMapping("/delete")
    public ApiResponse<String> deleteAddress(@RequestParam("addressId") Integer addressId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = addressService.deleteAddress(addressId, (Integer) userId);
            if (success) {
                return ApiResponse.success("删除地址成功");
            } else {
                return ApiResponse.error(500, "删除地址失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "删除地址失败: " + e.getMessage());
        }
    }

    /**
     * 设置默认地址
     */
    @PostMapping("/set-default")
    public ApiResponse<String> setDefaultAddress(@RequestParam("addressId") Integer addressId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = addressService.setDefaultAddress(addressId, (Integer) userId);
            if (success) {
                return ApiResponse.success("设置默认地址成功");
            } else {
                return ApiResponse.error(500, "设置默认地址失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "设置默认地址失败: " + e.getMessage());
        }
    }
}

