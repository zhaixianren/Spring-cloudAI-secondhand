package com.secondhand.service;

public interface VerificationCodeService {
    String generateAndSend(String phone);

    boolean verify(String phone, String code);

    void clear(String phone);
}
