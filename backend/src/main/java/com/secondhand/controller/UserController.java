package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.UserService;
import com.secondhand.config.AppProperties;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

/**
 * 用户控制器：个人资料查询/修改与交易记录。
 */
@RestController
@RequestMapping("/api/user")
@Validated
public class UserController {
	private final UserService userService;
	private final AppProperties appProperties;

	public UserController(UserService userService, AppProperties appProperties) {
		this.userService = userService;
		this.appProperties = appProperties;
	}

	private String uploadDir() { return appProperties.getUploadDir(); }

    /** 获取当前用户的个人资料。 */
    @GetMapping("/profile")
	public ApiResponse<Map<String, Object>> profile(HttpSession session) {
		Object uid = session.getAttribute("USER_ID");
		if (uid == null) return ApiResponse.error(401, "未登录");
		Map<String, Object> data = userService.getProfile((Integer) uid);
		return ApiResponse.success(data);
	}

    /** 更新当前用户的个人资料（昵称/头像/地址）。 */
    @PostMapping("/profile")
	public ApiResponse<Boolean> update(HttpSession session,
	                                   @RequestParam(value = "nickname", required = false) String nickname,
	                                   @RequestParam(value = "avatarUrl", required = false) String avatarUrl,
	                                   @RequestParam(value = "address", required = false) String address) {
		Object uid = session.getAttribute("USER_ID");
		if (uid == null) return ApiResponse.error(401, "未登录");
		boolean ok = userService.updateProfile((Integer) uid, nickname, avatarUrl, address);
		return ApiResponse.success(ok);
	}

    /** 上传头像图片。 */
    @PostMapping("/avatar/upload")
	public ApiResponse<String> uploadAvatar(@RequestParam("file") MultipartFile file, HttpSession session) throws IOException {
		Object uid = session.getAttribute("USER_ID");
		if (uid == null) return ApiResponse.error(401, "未登录");
		
		if (file == null || file.isEmpty()) {
			return ApiResponse.error(400, "未选择文件");
		}
		
		// 获取上传目录
		String uploadDirConfig = uploadDir();
		Path dir;
		if (!Paths.get(uploadDirConfig).isAbsolute()) {
			Path currentDir = Paths.get("").toAbsolutePath();
			Path backendDir = currentDir.resolve("backend");
			if (Files.exists(backendDir) && Files.isDirectory(backendDir)) {
				dir = backendDir.resolve(uploadDirConfig).toAbsolutePath().normalize();
			} else {
				Path targetDir = currentDir.resolve("target");
				Path srcDir = currentDir.resolve("src");
				if (Files.exists(targetDir) || Files.exists(srcDir)) {
					dir = currentDir.resolve(uploadDirConfig).toAbsolutePath().normalize();
				} else {
					dir = currentDir.resolve(uploadDirConfig).toAbsolutePath().normalize();
				}
			}
		} else {
			dir = Paths.get(uploadDirConfig).toAbsolutePath().normalize();
		}
		
		if (!Files.exists(dir)) {
			Files.createDirectories(dir);
		}
		
		// 验证文件格式
		String original = file.getOriginalFilename();
		String ext = StringUtils.getFilenameExtension(original);
		if (ext == null) ext = "";
		String lowerExt = ext.toLowerCase();
		if (!lowerExt.equals("jpg") && !lowerExt.equals("jpeg") && !lowerExt.equals("png") && !lowerExt.equals("gif")) {
			return ApiResponse.error(400, "仅支持 JPG/PNG/GIF 格式");
		}
		
		// 生成文件名：avatar_用户ID_时间戳.扩展名
		String filename = "avatar_" + uid + "_" + System.currentTimeMillis() + "." + lowerExt;
		Path dest = dir.resolve(filename);
		file.transferTo(dest.toFile());
		
		String url = "/uploads/" + filename;
		// 更新用户头像
		userService.updateProfile((Integer) uid, null, url, null);
		
		return ApiResponse.success("上传成功", url);
	}

    /** 分页获取当前用户的交易记录（卖家/买家）。 */
    @GetMapping("/trades")
	public ApiResponse<Map<String, Object>> trades(HttpSession session,
	                                        @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
	                                        @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
		Object uid = session.getAttribute("USER_ID");
		if (uid == null) return ApiResponse.error(401, "未登录");
		Map<String, Object> data = userService.getTradeHistory((Integer) uid, page, size);
		return ApiResponse.success(data);
	}
}
