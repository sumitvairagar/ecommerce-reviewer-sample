package com.ecommerce.inventory.service;

import com.ecommerce.inventory.domain.InventoryItem;
import com.ecommerce.inventory.domain.ProcessedEvent;
import com.ecommerce.inventory.repository.InventoryRepository;
import com.ecommerce.inventory.repository.ProcessedEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private ProcessedEventRepository processedEventRepository;

    private InventoryService service;

    @BeforeEach
    void setUp() {
        service = new InventoryService(inventoryRepository, processedEventRepository);
    }

    @Test
    void reserve_succeeds_when_stock_sufficient() {
        InventoryItem item = new InventoryItem("SKU-001", 10);
        when(inventoryRepository.findById("SKU-001")).thenReturn(Optional.of(item));

        boolean result = service.reserve("SKU-001", 5);

        assertThat(result).isTrue();
        verify(inventoryRepository).save(item);
    }

    @Test
    void reserve_fails_when_stock_insufficient() {
        InventoryItem item = new InventoryItem("SKU-001", 3);
        when(inventoryRepository.findById("SKU-001")).thenReturn(Optional.of(item));

        boolean result = service.reserve("SKU-001", 5);

        assertThat(result).isFalse();
        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void reserve_throws_when_sku_not_found() {
        when(inventoryRepository.findById("UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve("UNKNOWN", 1))
                .isInstanceOf(SkuNotFoundException.class);
    }

    @Test
    void handleOrderCreated_is_idempotent() {
        when(processedEventRepository.existsById("order-1")).thenReturn(true);

        service.handleOrderCreated("order-1", "SKU-001", 2);

        verify(inventoryRepository, never()).findById(any());
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    void handleOrderCreated_decrements_stock_on_first_processing() {
        when(processedEventRepository.existsById("order-1")).thenReturn(false);
        InventoryItem item = new InventoryItem("SKU-001", 10);
        when(inventoryRepository.findById("SKU-001")).thenReturn(Optional.of(item));

        service.handleOrderCreated("order-1", "SKU-001", 3);

        verify(inventoryRepository).save(item);
        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }
}
