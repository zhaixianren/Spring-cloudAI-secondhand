package com.secondhand;

import com.secondhand.config.AppProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.sql.init.SqlInitializationAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = {
    SqlInitializationAutoConfiguration.class
})
@EnableScheduling
@EnableConfigurationProperties({AppProperties.class})
@MapperScan("com.secondhand.mapper")
public class SecondhandBackendApplication {
    /**
     * 应用入口方法。
     * 启动 Spring 上下文并运行内置服务器。 
     */
    public static void main(String[] args) {
        SpringApplication.run(SecondhandBackendApplication.class, args);
    }
}


