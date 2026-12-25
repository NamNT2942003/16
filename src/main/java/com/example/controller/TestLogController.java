package com.example.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestLogController {

    private static final Logger log = LoggerFactory.getLogger(TestLogController.class);

    @GetMapping("/test-log")
    public String testLog() {
        log.info("[E-Commerce] INFO - Nhan yeu cau kiem tra he thong logging tai API /test-log");
        log.warn("[E-Commerce] WARN - Canh bao: Ton kho san pham SKU-9981 sap cham nguong toi thieu!");
        throw new IllegalStateException("Loi nghiep vu gia lap khi xu ly thanh toan don hang tai /test-log!");
    }
}
