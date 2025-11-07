package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.CreditService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 信用分控制器：查看当前信用分、日志与手动重算。
 */
@RestController
@RequestMapping("/api/credit")
public class CreditController {
	private final CreditService creditService;
	public CreditController(CreditService creditService) { this.creditService = creditService; }

    /** 获取当前用户的信用分快照。 */
    @GetMapping("/me")
	public ApiResponse<Map<String, Object>> me(HttpSession session) {
		Object uid = session.getAttribute("USER_ID");
		if (uid == null) return ApiResponse.error(401, "未登录");
		return ApiResponse.success(creditService.getUserCredit((Integer) uid));
	}

    /** 分页获取信用分变动日志。 */
    @GetMapping("/me/logs")
	public ApiResponse<Map<String, Object>> myLogs(HttpSession session,
	                                           @RequestParam(defaultValue = "1") @Min(1) int page,
	                                           @RequestParam(defaultValue = "10") @Min(1) int size) {
		Object uid = session.getAttribute("USER_ID");
		if (uid == null) return ApiResponse.error(401, "未登录");
		return ApiResponse.success(creditService.getUserCreditLogs((Integer) uid, page, size));
	}

    /** 手动触发为所有用户重算信用分。 */
    @PostMapping("/recompute")
	public ApiResponse<Void> recompute() {
		creditService.recomputeAll();
		return ApiResponse.success(null);
	}
}
