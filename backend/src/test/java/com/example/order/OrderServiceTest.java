package com.example.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// 202310774
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    PaymentGateway gateway;

    @InjectMocks
    OrderService service;

    @Test
    void checkoutShouldReturnPaidWithCorrectTotal() {
        when(gateway.charge("C-1", 60.0)).thenReturn(true);

        Order order = service.checkout("C-1", 2, 30);

        assertEquals("PAID", order.getStatus());
        assertEquals(60.0, order.getTotal(), 0.001);
        verify(gateway).charge("C-1", 60.0);
    }

    @Test
    void checkoutShouldReturnFailedWhenPaymentDeclined() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(false);

        Order order = service.checkout("C-1", 2, 30);

        assertEquals("FAILED", order.getStatus());
    }

    @Test
    void checkoutShouldRejectNullCustomerId() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout(null, 1, 10));
        verifyNoInteractions(gateway);
    }

    @Test
    void checkoutShouldRejectBlankCustomerId() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("  ", 1, 10));
        verifyNoInteractions(gateway);
    }

    @Test
    void checkoutShouldRejectZeroQuantity() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", 0, 10));
        verifyNoInteractions(gateway);
    }

    @Test
    void checkoutShouldRejectNegativeQuantity() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", -3, 10));
        verifyNoInteractions(gateway);
    }

    @Test
    void checkoutShouldRejectZeroUnitPrice() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", 1, 0));
        verifyNoInteractions(gateway);
    }

    @Test
    void checkoutShouldRejectNegativeUnitPrice() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", 1, -5));
        verifyNoInteractions(gateway);
    }

    @Test
    void subtotalOfExactly100ShouldNotGetDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 2, 50); // subtotal = 100

        assertEquals(100.0, order.getTotal(), 0.001);
        ArgumentCaptor<Double> charged = ArgumentCaptor.forClass(Double.class);
        verify(gateway).charge(eq("C-1"), charged.capture());
        assertEquals(100.0, charged.getValue(), 0.001);
    }

    @Test
    void subtotalJustAbove100ShouldGet10PercentDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 1, 100.01); // subtotal = 100.01

        assertEquals(90.009, order.getTotal(), 0.001);
        ArgumentCaptor<Double> charged = ArgumentCaptor.forClass(Double.class);
        verify(gateway).charge(eq("C-1"), charged.capture());
        assertEquals(90.009, charged.getValue(), 0.001);
    }

    @Test
    void createdOrderShouldBeFoundById() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 1, 10);

        assertTrue(service.findById(order.getId()).isPresent());
        assertTrue(service.findById("missing").isEmpty());
    }
}
