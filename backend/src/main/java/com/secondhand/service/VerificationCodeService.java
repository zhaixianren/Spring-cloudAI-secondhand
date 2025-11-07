package com.secondhand.service;

/**
 * 验证码服务：生成和验证手机验证码。
 */
public interface VerificationCodeService {
    /** 生成并发送验证码（模拟，输出到控制台）。 */
    String generateAndSend(String phone);
    /** 验证验证码是否正确。 */
    boolean verify(String phone, String code);
    /** 清除验证码（验证成功后或过期后）。 */
    void clear(String phone);
}





