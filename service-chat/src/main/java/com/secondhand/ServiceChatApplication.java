package com.secondhand;

import com.secondhand.config.AppProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.sql.init.SqlInitializationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

import com.secondhand.config.AiDeepseekProperties;
import com.secondhand.config.CustomerServiceProperties;

@SpringBootApplication(exclude = {
        SqlInitializationAutoConfiguration.class
})
@EnableConfigurationProperties({AppProperties.class, AiDeepseekProperties.class, CustomerServiceProperties.class})
@MapperScan("com.secondhand.mapper")
@EnableFeignClients(basePackages = "com.secondhand")
@EnableAsync
public class ServiceChatApplication {
    public static void main(String[] args) {
        SpringApplication.run(ServiceChatApplication.class, args);
    }
}

