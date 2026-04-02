package com.secondhand.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Local-only routes used for smoke testing during service split.
 * <p>
 * Nacos may provide a broad "/api/**" route. These routes ensure
 * health/test endpoints always reach the new {@code service-user} for quick verification.
 */
@Configuration
public class GatewayLocalRoutesConfig {

    @Bean
    public RouteLocator gatewayLocalSmokeRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("local-health", r -> r.order(-1).path("/api/health").uri("http://localhost:8087"))
                .route("local-health-slash", r -> r.order(-1).path("/api/health/**").uri("http://localhost:8087"))
                .route("local-test", r -> r.order(-1).path("/api/test/**").uri("http://localhost:8087"))
                .route("local-auth", r -> r.order(-1).path("/api/auth/**").uri("http://localhost:8087"))
                .route("local-follow", r -> r.order(-1).path("/api/follow/**").uri("http://localhost:8087"))
                .route("local-collect", r -> r.order(-1).path("/api/collect/**").uri("http://localhost:8087"))
                .route("local-user", r -> r.order(-1).path("/api/user/**").uri("http://localhost:8087"))
                .route("local-address", r -> r.order(-1).path("/api/address/**").uri("http://localhost:8087"))
                .route("local-shop", r -> r.order(-1).path("/api/shop/**").uri("http://localhost:8087"))
                .route("local-admin", r -> r.order(-1).path("/api/admin/**").uri("http://localhost:8087"))
                .route("local-credit", r -> r.order(-1).path("/api/credit/**").uri("http://localhost:8087"))
                .build();
    }
}

