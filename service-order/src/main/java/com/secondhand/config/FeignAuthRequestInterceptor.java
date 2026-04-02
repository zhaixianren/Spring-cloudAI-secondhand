package com.secondhand.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignAuthRequestInterceptor {

    @Bean
    public RequestInterceptor requestInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate template) {
                ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attrs == null) return;
                HttpServletRequest request = attrs.getRequest();
                if (request == null) return;

                String auth = request.getHeader("Authorization");
                if (auth != null && !auth.isBlank()) {
                    template.header("Authorization", auth);
                }
                String gw = request.getHeader("X-Gateway-Auth");
                if (gw != null && !gw.isBlank()) {
                    template.header("X-Gateway-Auth", gw);
                }
                String uid = request.getHeader("X-User-Id");
                if (uid != null && !uid.isBlank()) {
                    template.header("X-User-Id", uid);
                }
                String role = request.getHeader("X-User-Role");
                if (role != null && !role.isBlank()) {
                    template.header("X-User-Role", role);
                }
            }
        };
    }
}

