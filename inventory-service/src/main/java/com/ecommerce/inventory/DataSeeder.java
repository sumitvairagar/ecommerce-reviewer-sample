package com.ecommerce.inventory;

import com.ecommerce.inventory.domain.InventoryItem;
import com.ecommerce.inventory.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedInventory(InventoryRepository repository) {
        return args -> {
            repository.save(new InventoryItem("SKU-WIDGET-001", 100));
            repository.save(new InventoryItem("SKU-GADGET-002", 50));
            repository.save(new InventoryItem("SKU-GIZMO-003", 200));
        };
    }
}
