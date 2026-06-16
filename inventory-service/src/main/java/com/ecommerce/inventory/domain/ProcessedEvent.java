package com.ecommerce.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * Tracks which order events have already been processed to ensure idempotent consumption.
 */
@Entity
public class ProcessedEvent {

    @Id
    private String orderId;

    protected ProcessedEvent() {}

    public ProcessedEvent(String orderId) {
        this.orderId = orderId;
    }

    public String getOrderId() { return orderId; }
}
