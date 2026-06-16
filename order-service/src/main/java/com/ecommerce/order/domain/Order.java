package com.ecommerce.order.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String idempotencyKey;

    private String customerId;
    private String sku;
    private int quantity;
    private long priceInCents;
    private double totalPrice;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private Instant createdAt;

    protected Order() {}

    public Order(String idempotencyKey, String customerId, String sku, int quantity, long priceInCents) {
        this.idempotencyKey = idempotencyKey;
        this.customerId = customerId;
        this.sku = sku;
        this.quantity = quantity;
        this.priceInCents = priceInCents;
        this.totalPrice = quantity * (priceInCents / 100.0);
        this.status = OrderStatus.CONFIRMED;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getCustomerId() { return customerId; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public long getPriceInCents() { return priceInCents; }
    public double getTotalPrice() { return totalPrice; }
    public OrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
