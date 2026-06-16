package com.ecommerce.inventory.event;

import com.ecommerce.inventory.service.InventoryService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedConsumer.class);
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OrderCreatedConsumer(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @KafkaListener(topics = "orders", groupId = "inventory-service")
    public void onOrderCreated(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String orderId = node.get("orderId").asText();
            String sku = node.get("sku").asText();
            int quantity = node.get("quantity").asInt();
            inventoryService.handleOrderCreated(orderId, sku, quantity);
        } catch (Exception e) {
            log.error("Failed to process OrderCreated event", e);
        }
    }
}
