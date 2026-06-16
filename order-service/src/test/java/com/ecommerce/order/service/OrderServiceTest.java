package com.ecommerce.order.service;

import com.ecommerce.order.domain.Order;
import com.ecommerce.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private InventoryClient inventoryClient;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, inventoryClient, kafkaTemplate);
    }

    @Test
    void createOrder_returns_existing_order_for_duplicate_idempotencyKey() {
        Order existing = new Order("key-1", "cust-1", "SKU-001", 2, 0L);
        when(orderRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        Order result = orderService.createOrder("key-1", "cust-1", "SKU-001", 2);

        assertThat(result).isSameAs(existing);
        verify(inventoryClient, never()).reserve(any(), anyInt());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createOrder_throws_when_stock_insufficient() {
        when(orderRepository.findByIdempotencyKey("key-2")).thenReturn(Optional.empty());
        when(inventoryClient.reserve("SKU-001", 5)).thenReturn(false);

        assertThatThrownBy(() -> orderService.createOrder("key-2", "cust-1", "SKU-001", 5))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void createOrder_persists_order_when_stock_reserved() {
        when(orderRepository.findByIdempotencyKey("key-3")).thenReturn(Optional.empty());
        when(inventoryClient.reserve("SKU-001", 1)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder("key-3", "cust-1", "SKU-001", 1);

        assertThat(result.getSku()).isEqualTo("SKU-001");
        assertThat(result.getQuantity()).isEqualTo(1);
        verify(orderRepository).save(any(Order.class));
    }
}
