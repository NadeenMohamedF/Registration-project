package com.uni.registration.feign;

import com.uni.registration.security.JwtService;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Every Feign call carries a short-lived SERVICE token so peers can authenticate the caller. */
@Configuration
public class FeignConfig {
    @Bean
    RequestInterceptor serviceTokenInterceptor(JwtService jwt) {
        return template -> template.header("Authorization", "Bearer " + jwt.createServiceToken());
    }
}
