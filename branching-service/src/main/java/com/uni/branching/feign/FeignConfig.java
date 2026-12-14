package com.uni.branching.feign;

import com.uni.branching.security.JwtService;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {
    @Bean
    RequestInterceptor serviceTokenInterceptor(JwtService jwt) {
        return template -> template.header("Authorization", "Bearer " + jwt.createServiceToken());
    }
}
