package com.example.service;

import com.example.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public Map<String, Object> processOrderLookup(String orderId) {
        log.info("[Service] Bat dau xu ly nghiep vu kiem tra don hang orderId={}", orderId);
        Map<String, Object> order = orderRepository.findOrderById(orderId);
        log.info("[Service] Hoan tat xu ly nghiep vu cho don hang orderId={}", orderId);
        return order;
    }
}
