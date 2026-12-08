package com.example.christmas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ChristmasCardApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChristmasCardApplication.class, args);
    }
}
