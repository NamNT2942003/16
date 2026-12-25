package com.example.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
public class OrderRepository {

    private static final Logger log = LoggerFactory.getLogger(OrderRepository.class);

    public Map<String, Object> findOrderById(String orderId) {
        log.debug("[Repository] Chi tiet cau truy van SQL cho orderId={}", orderId);
        log.info("[Repository] Truy van thanh cong du lieu don hang orderId={} tu Database", orderId);
        return Map.of(
                "orderId", orderId,
                "status", "PAID",
                "amount", 250000
        );
    }
}
