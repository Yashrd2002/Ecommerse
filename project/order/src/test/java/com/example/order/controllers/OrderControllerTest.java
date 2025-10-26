package com.example.order.controllers;

import com.example.order.model.Order;
import com.example.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class OrderControllerTest {

    @InjectMocks
    private OrderController orderController;

    @Mock
    private OrderService orderService;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testPlaceOrder() {
        String username = "testuser";
        Order order = new Order();
        order.setOrderId(1L);
        when(orderService.placeOrder(username)).thenReturn(order);

        ResponseEntity<Order> response = orderController.placeOrder(username);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals(1L, response.getBody().getOrderId());
    }

    @Test
    public void testGetOrdersByUser() {
        String username = "testuser";
        Order order = new Order();
        order.setOrderId(1L);
        when(orderService.getOrdersByUserId(username)).thenReturn(List.of(order));

        ResponseEntity<List<Order>> response = orderController.getOrdersByUser(username);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals(1, response.getBody().size());
    }

    @Test
    public void testGetOrdersBySeller() {
        Long sellerId = 100L;
        Order order = new Order();
        order.setOrderId(1L);
        when(orderService.getOrdersBySellerId(sellerId)).thenReturn(List.of(order));

        ResponseEntity<List<Order>> response = orderController.getOrdersBySeller(sellerId);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals(1, response.getBody().size());
    }
    

    @Test
    public void testGetOrdersBySellerId() {
        Order order = new Order();
        when(orderService.getOrdersBySellerId(1L)).thenReturn(List.of(order));

        ResponseEntity<List<Order>> response = orderController.getOrdersBySellerId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals(order, response.getBody().get(0));
    }  
}
