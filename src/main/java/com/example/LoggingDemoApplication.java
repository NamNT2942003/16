package com.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class LoggingDemoApplication {

    private static final Logger log = LoggerFactory.getLogger(LoggingDemoApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(LoggingDemoApplication.class, args);
    }

    @Bean
    public CommandLineRunner demoLogLevels() {
        return args -> {
            log.trace("[com.example] TRACE log - Chi tiet luong du lieu");
            log.debug("[com.example] DEBUG log - Thong tin debug chi tiet");
            log.info("[com.example] INFO log  - Ung dung hoat dong binh thuong");
            log.warn("[com.example] WARN log  - Canh bao nhe");
            log.error("[com.example] ERROR log - Loi nghiep vu mau");
        };
    }
}
