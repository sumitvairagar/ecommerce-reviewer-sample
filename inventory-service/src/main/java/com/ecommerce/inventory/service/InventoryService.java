package com.ecommerce.inventory.service;

import com.ecommerce.inventory.domain.InventoryItem;
import com.ecommerce.inventory.domain.ProcessedEvent;
import com.ecommerce.inventory.repository.InventoryRepository;
import com.ecommerce.inventory.repository.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventoryRepository;
    private final ProcessedEventRepository processedEventRepository;

    public InventoryService(InventoryRepository inventoryRepository,
                            ProcessedEventRepository processedEventRepository) {
        this.inventoryRepository = inventoryRepository;
        this.processedEventRepository = processedEventRepository;
    }

    public InventoryItem getStock(String sku) {
        return inventoryRepository.findById(sku)
                .orElseThrow(() -> new SkuNotFoundException(sku));
    }

    @Transactional
    public boolean reserve(String sku, int quantity) {
        InventoryItem item = inventoryRepository.findById(sku)
                .orElseThrow(() -> new SkuNotFoundException(sku));
        boolean reserved = item.reserve(quantity);
        if (reserved) {
            inventoryRepository.save(item);
            log.info("Reserved {} units of sku={}", quantity, sku);
        } else {
            log.warn("Insufficient stock for sku={}, requested={}, available={}", sku, quantity, item.getQuantity());
        }
        return reserved;
    }

    @Transactional
    public void handleOrderCreated(String orderId, String sku, int quantity) {
        if (processedEventRepository.existsById(orderId)) {
            log.info("Order already processed, skipping orderId={}", orderId);
            return;
        }
        inventoryRepository.findById(sku).ifPresent(item -> {
            item.decrement(quantity);
            inventoryRepository.save(item);
        });
        processedEventRepository.save(new ProcessedEvent(orderId));
        log.info("Processed OrderCreated event orderId={}, sku={}, quantity={}", orderId, sku, quantity);
    }
}
