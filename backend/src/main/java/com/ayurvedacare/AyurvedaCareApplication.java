package com.ayurvedacare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AyurvedaCareApplication {
    public static void main(String[] args) {
        SpringApplication.run(AyurvedaCareApplication.class, args);
    }
}
