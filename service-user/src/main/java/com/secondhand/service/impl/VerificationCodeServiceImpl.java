package com.secondhand.service.impl;

import com.secondhand.service.VerificationCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class VerificationCodeServiceImpl implements VerificationCodeService {

    private static final Logger log = LoggerFactory.getLogger(VerificationCodeServiceImpl.class);
    private static final long CODE_EXPIRE_TIME = 5 * 60 * 1000;
    private final Map<String, CodeInfo> codeStore = new ConcurrentHashMap<>();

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
        Random random = new Random();
        String code = String.format("%06d", random.nextInt(1000000));
        codeStore.put(phone, new CodeInfo(code));
        log.info("Generated verification code for phone: {}, code: {}", phone, code);
        return code;
    }

    @Override
    public boolean verify(String phone, String code) {
        CodeInfo codeInfo = codeStore.get(phone);
        if (codeInfo == null) {
            return false;
        }
        if (codeInfo.isExpired()) {
            codeStore.remove(phone);
            return false;
        }
        boolean isValid = codeInfo.code.equals(code);
        if (isValid) {
            codeStore.remove(phone);
        }
        return isValid;
    }

    @Override
    public void clear(String phone) {
        codeStore.remove(phone);
    }
}
