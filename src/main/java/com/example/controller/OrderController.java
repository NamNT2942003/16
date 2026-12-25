package com.example.controller;

import com.example.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrder(@PathVariable String orderId) {
        log.info("[Controller] Nhan HTTP GET /api/orders/{}", orderId);
        Map<String, Object> result = orderService.processOrderLookup(orderId);
        log.info("[Controller] Tra ket qua thanh cong cho don hang {}", orderId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/test-error")
    public ResponseEntity<Map<String, String>> triggerException() {
        log.info("[Controller] Nhan HTTP GET /api/orders/test-error de kiem tra JSON stack_trace");
        try {
            int invalidCalculation = 100 / 0;
            return ResponseEntity.ok(Map.of("result", String.valueOf(invalidCalculation)));
        } catch (Exception ex) {
            log.error("[Controller] Phat sinh Exception nghiem trong khi tinh toan thanh toan don hang!", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", ex.getMessage()));
        }
    }
}
