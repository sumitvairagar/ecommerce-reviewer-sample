package com.ecommerce.order.controller;

import com.ecommerce.order.domain.Order;
import com.ecommerce.order.service.InsufficientStockException;
import com.ecommerce.order.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@RequestBody CreateOrderRequest request) {
        Order order = orderService.createOrder(
                request.idempotencyKey(), request.customerId(), request.sku(), request.quantity());
        return ResponseEntity.ok(toResponse(order));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String id) {
        return orderService.getOrder(id)
                .map(order -> ResponseEntity.ok(toResponse(order)))
                .orElse(ResponseEntity.notFound().build());
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(InsufficientStockException e) {
        return ResponseEntity.status(409).body(new ErrorResponse(e.getMessage()));
    }

    private OrderResponse toResponse(Order order) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getSku(),
                order.getQuantity(), order.getPriceInCents(), order.getStatus().name());
    }

    public record CreateOrderRequest(String idempotencyKey, String customerId, String sku, int quantity) {}
    public record OrderResponse(String id, String customerId, String sku, int quantity, long priceInCents, String status) {}
    public record ErrorResponse(String error) {}
}
