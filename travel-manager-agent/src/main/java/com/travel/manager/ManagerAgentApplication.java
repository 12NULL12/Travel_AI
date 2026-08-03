package com.travel.manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(
        scanBasePackages = "com.travel",
        exclude = UserDetailsServiceAutoConfiguration.class
)
public class ManagerAgentApplication {
    public static void main(String[] args) {
        SpringApplication.run(ManagerAgentApplication.class, args);
    }
}
