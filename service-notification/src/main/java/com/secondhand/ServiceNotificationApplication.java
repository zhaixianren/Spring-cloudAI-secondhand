package com.secondhand;

import com.secondhand.config.AppProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.sql.init.SqlInitializationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication(exclude = {
        SqlInitializationAutoConfiguration.class
})
@EnableConfigurationProperties({AppProperties.class})
@MapperScan("com.secondhand.mapper")
public class ServiceNotificationApplication {
    public static void main(String[] args) {
        SpringApplication.run(ServiceNotificationApplication.class, args);
    }
}

