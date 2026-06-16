package com.ecommerce.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Map;

@Component
public class InventoryClient {

    private static final Logger log = LoggerFactory.getLogger(InventoryClient.class);
    private final RestTemplate restTemplate;
    private final String inventoryServiceUrl;

    public InventoryClient(RestTemplateBuilder builder,
                           @Value("${inventory.service.url}") String inventoryServiceUrl) {
        this.inventoryServiceUrl = inventoryServiceUrl;
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(Duration.ofSeconds(5))
                .build();
    }

    public boolean reserve(String sku, int quantity) {
        try {
            ResponseEntity<Void> response = restTemplate.postForEntity(
                    inventoryServiceUrl + "/inventory/reserve",
                    Map.of("sku", sku, "quantity", quantity),
                    Void.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.error("Failed to reserve stock sku={}, quantity={}", sku, quantity, e);
            return false;
        }
    }
}
