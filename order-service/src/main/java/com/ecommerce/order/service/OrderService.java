package com.ecommerce.order.service;

import com.ecommerce.order.domain.Order;
import com.ecommerce.order.repository.OrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OrderService(OrderRepository orderRepository,
                        InventoryClient inventoryClient,
                        KafkaTemplate<String, String> kafkaTemplate) {
        this.orderRepository = orderRepository;
        this.inventoryClient = inventoryClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public Order createOrder(String idempotencyKey, String customerId, String sku, int quantity) {
        // Idempotency check
        Optional<Order> existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Duplicate order request, returning existing order for idempotencyKey={}", idempotencyKey);
            return existing.get();
        }

        // Reserve stock via inventory-service
        boolean reserved = inventoryClient.reserve(sku, quantity);
        if (!reserved) {
            throw new InsufficientStockException(sku, quantity);
        }

        // Persist order
        Order order = new Order(idempotencyKey, customerId, sku, quantity, 0L);
        order = orderRepository.save(order);
        log.info("Order created orderId={}, customerId={}", order.getId(), customerId);

        // Publish AFTER commit (Domain Rule #3)
        final Order savedOrder = order;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publishOrderCreated(savedOrder);
            }
        });

        return order;
    }

    public Optional<Order> getOrder(String id) {
        log.info("Fetching order id={}", id);
        return orderRepository.findById(id);
    }

    private void publishOrderCreated(Order order) {
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "orderId", order.getId(),
                    "customerId", order.getCustomerId(),
                    "sku", order.getSku(),
                    "quantity", order.getQuantity()
            ));
            kafkaTemplate.send("orders", order.getId(), payload);
            log.info("Published OrderCreated event for orderId={}", order.getId());
        } catch (Exception e) {
            log.error("Failed to publish OrderCreated event for orderId={}", order.getId(), e);
        }
    }
}
