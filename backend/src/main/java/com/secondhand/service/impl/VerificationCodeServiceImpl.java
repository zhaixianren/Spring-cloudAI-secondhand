package com.secondhand.service.impl;

import com.secondhand.service.VerificationCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Random;

/**
 * 验证码服务实现：在内存中存储验证码，控制台输出。
 */
@Service
public class VerificationCodeServiceImpl implements VerificationCodeService {
    private static final Logger log = LoggerFactory.getLogger(VerificationCodeServiceImpl.class);
    // 存储验证码：phone -> {code, timestamp}
    private final Map<String, CodeInfo> codeStore = new ConcurrentHashMap<>();
    // 验证码有效期：5分钟
    private static final long CODE_EXPIRE_TIME = 5 * 60 * 1000;
    
    private static class CodeInfo {
        String code;
        long timestamp;
        
        CodeInfo(String code) {
            this.code = code;
            this.timestamp = System.currentTimeMillis();
        }
        
        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CODE_EXPIRE_TIME;
        }
    }
    
    @Override
    public String generateAndSend(String phone) {
        // 生成6位数字验证码
        Random random = new Random();
        String code = String.format("%06d", random.nextInt(1000000));
        
        // 存储验证码
        codeStore.put(phone, new CodeInfo(code));
        
        // 输出到控制台
        System.out.println("========================================");
        System.out.println("【验证码】手机号: " + phone);
        System.out.println("【验证码】验证码: " + code);
        System.out.println("【验证码】有效期: 5分钟");
        System.out.println("========================================");
        log.info("Generated verification code for phone: {}, code: {}", phone, code);
        
        return code;
    }
    
    @Override
    public boolean verify(String phone, String code) {
        CodeInfo codeInfo = codeStore.get(phone);
        if (codeInfo == null) {
            log.warn("No verification code found for phone: {}", phone);
            return false;
        }
        
        if (codeInfo.isExpired()) {
            codeStore.remove(phone);
            log.warn("Verification code expired for phone: {}", phone);
            return false;
        }
        
        boolean isValid = codeInfo.code.equals(code);
        if (isValid) {
            // 验证成功后清除
            codeStore.remove(phone);
            log.info("Verification code verified successfully for phone: {}", phone);
        } else {
            log.warn("Invalid verification code for phone: {}, expected: {}, got: {}", 
                    phone, codeInfo.code, code);
        }
        
        return isValid;
    }
    
    @Override
    public void clear(String phone) {
        codeStore.remove(phone);
        log.info("Cleared verification code for phone: {}", phone);
    }
}





