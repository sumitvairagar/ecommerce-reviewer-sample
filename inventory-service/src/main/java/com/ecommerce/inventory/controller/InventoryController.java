package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.domain.InventoryItem;
import com.ecommerce.inventory.service.InventoryService;
import com.ecommerce.inventory.service.SkuNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/{sku}")
    public ResponseEntity<StockResponse> getStock(@PathVariable String sku) {
        InventoryItem item = inventoryService.getStock(sku);
        return ResponseEntity.ok(new StockResponse(item.getSku(), item.getQuantity()));
    }

    @PostMapping("/reserve")
    public ResponseEntity<Void> reserve(@RequestBody ReserveRequest request) {
        boolean success = inventoryService.reserve(request.sku(), request.quantity());
        if (success) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(409).build();
    }

    @ExceptionHandler(SkuNotFoundException.class)
    public ResponseEntity<String> handleNotFound(SkuNotFoundException e) {
        return ResponseEntity.notFound().build();
    }

    public record StockResponse(String sku, int quantity) {}
    public record ReserveRequest(String sku, int quantity) {}
}
