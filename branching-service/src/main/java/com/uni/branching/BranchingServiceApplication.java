package com.uni.branching;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class BranchingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BranchingServiceApplication.class, args);
    }
}
