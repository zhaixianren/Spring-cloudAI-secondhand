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

    @GetMapping("/list")
    public ApiResponse<List<Map<String, Object>>> list(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(addressService.getUserAddresses((Integer) userId));
    }

    @GetMapping("/default")
    public ApiResponse<Map<String, Object>> defaultAddress(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(addressService.getDefaultAddress((Integer) userId));
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> add(
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "isDefault", required = false) Boolean isDefault,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(addressService.addAddress((Integer) userId, receiverName, receiverPhone, receiverAddress, isDefault));
    }

    /**
     * 兼容旧前端：POST /api/address/add
     */
    @PostMapping("/add")
    public ApiResponse<Map<String, Object>> addLegacy(
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "isDefault", required = false) Boolean isDefault,
            HttpSession session) {
        return add(receiverName, receiverPhone, receiverAddress, isDefault, session);
    }

    @PutMapping("/{addressId}")
    public ApiResponse<Boolean> update(
            @PathVariable("addressId") Integer addressId,
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "isDefault", required = false) Boolean isDefault,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) return ApiResponse.error(401, "未登录");
        boolean ok = addressService.updateAddress(addressId, (Integer) userId, receiverName, receiverPhone, receiverAddress, isDefault);
        return ok ? ApiResponse.success(true) : ApiResponse.error(500, "更新失败");
    }

    @DeleteMapping("/{addressId}")
    public ApiResponse<Boolean> delete(
            @PathVariable("addressId") Integer addressId,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) return ApiResponse.error(401, "未登录");
        boolean ok = addressService.deleteAddress(addressId, (Integer) userId);
        return ok ? ApiResponse.success(true) : ApiResponse.error(500, "删除失败");
    }

    /**
     * 兼容旧前端：POST /api/address/update?addressId=...
     */
    @PostMapping("/update")
    public ApiResponse<Boolean> updateLegacy(
            @RequestParam("addressId") Integer addressId,
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "isDefault", required = false) Boolean isDefault,
            HttpSession session) {
        return update(addressId, receiverName, receiverPhone, receiverAddress, isDefault, session);
    }

    /**
     * 兼容旧前端：POST /api/address/delete?addressId=...
     */
    @PostMapping("/delete")
    public ApiResponse<Boolean> deleteLegacy(
            @RequestParam("addressId") Integer addressId,
            HttpSession session) {
        return delete(addressId, session);
    }

    @PostMapping("/{addressId}/default")
    public ApiResponse<Boolean> setDefault(
            @PathVariable("addressId") Integer addressId,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) return ApiResponse.error(401, "未登录");
        boolean ok = addressService.setDefaultAddress(addressId, (Integer) userId);
        return ok ? ApiResponse.success(true) : ApiResponse.error(500, "设置默认失败");
    }
}

