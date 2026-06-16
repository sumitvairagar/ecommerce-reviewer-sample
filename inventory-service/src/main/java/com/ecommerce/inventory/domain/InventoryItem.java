package com.ecommerce.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class InventoryItem {

    @Id
    private String sku;

    private int quantity;

    @Version
    private Long version;

    protected InventoryItem() {}

    public InventoryItem(String sku, int quantity) {
        this.sku = sku;
        this.quantity = quantity;
    }

    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }

    public boolean reserve(int amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (this.quantity < amount) return false;
        this.quantity -= amount;
        return true;
    }

    public void decrement(int amount) {
        this.quantity = Math.max(0, this.quantity - amount);
    }
}
