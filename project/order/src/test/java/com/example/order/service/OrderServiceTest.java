
package com.example.order.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;

import com.example.order.client.CartClient;
import com.example.order.client.UserClient;
import com.example.order.client.WalletClient;
import com.example.order.exceptions.APIException;
import com.example.order.exceptions.ResourceNotFoundException;
import com.example.order.model.Order;
import com.example.order.payload.AddressResponse;
import com.example.order.payload.CartItemResponse;
import com.example.order.payload.CartResponse;
import com.example.order.payload.UserResponse;
import com.example.order.payload.WalletResponse;
import com.example.order.repository.OrderRepository;

public class OrderServiceTest {

    @InjectMocks
    private OrderService orderService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartClient cartClient;

    @Mock
    private UserClient userClient;

    @Mock
    private WalletClient walletClient;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testPlaceOrder_Success() {
        String username = "testuser";
        UserResponse userResponse = new UserResponse();
        userResponse.setId(1L);
        AddressResponse address = new AddressResponse();
        address.setId(100L);
        CartItemResponse item = new CartItemResponse(10L, "Product", 2, 100.0, 90.0, 5L);
        CartResponse cartResponse = new CartResponse(List.of(item));
        WalletResponse walletResponse = new WalletResponse(500.0);

        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(userResponse));
        when(userClient.getAddresses(username)).thenReturn(ResponseEntity.ok(List.of(address)));
        when(cartClient.getCart(username)).thenReturn(cartResponse);
        when(walletClient.removeMoney(username, 180.0)).thenReturn(ResponseEntity.ok(walletResponse));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));

        Order order = orderService.placeOrder(username);

        assertNotNull(order);
        assertEquals("PLACED", order.getOrderStatus());
        assertEquals(1, order.getOrderItems().size());
        verify(cartClient).clearCart(username);
    }

    @Test
    public void testPlaceOrder_UserNotFound() {
        String username = "missinguser";
        when(userClient.getUser(username)).thenReturn(null);
        APIException ex = assertThrows(APIException.class, () -> orderService.placeOrder(username));
        assertTrue(ex.getMessage().contains("User not found"));
    }

    @Test
    public void testPlaceOrder_NoAddress() {
        String username = "noaddress";
        UserResponse userResponse = new UserResponse();
        userResponse.setId(1L);
        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(userResponse));
        when(userClient.getAddresses(username)).thenReturn(ResponseEntity.ok(Collections.emptyList()));
        APIException ex = assertThrows(APIException.class, () -> orderService.placeOrder(username));
        assertTrue(ex.getMessage().contains("No address found"));
    }

    @Test
    public void testPlaceOrder_EmptyCart() {
        String username = "emptycart";
        UserResponse userResponse = new UserResponse();
        userResponse.setId(1L);
        AddressResponse address = new AddressResponse();
        address.setId(100L);
        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(userResponse));
        when(userClient.getAddresses(username)).thenReturn(ResponseEntity.ok(List.of(address)));
        when(cartClient.getCart(username)).thenReturn(new CartResponse(Collections.emptyList()));
        APIException ex = assertThrows(APIException.class, () -> orderService.placeOrder(username));
        assertTrue(ex.getMessage().contains("Cart is empty"));
    }

    @Test
    public void testGetOrdersByUserId_Success() {
        String username = "user1";
        UserResponse userResponse = new UserResponse();
        userResponse.setId(1L);
        Order order = new Order();
        order.setOrderId(1L);
        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(userResponse));
        when(orderRepository.findByUserId(1L)).thenReturn(List.of(order));

        List<Order> orders = orderService.getOrdersByUserId(username);
        assertEquals(1, orders.size());
    }

    @Test
    public void testGetOrdersByUserId_UserNotFound() {
        String username = "nouser";
        when(userClient.getUser(username)).thenReturn(null);
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> orderService.getOrdersByUserId(username));
        assertTrue(ex.getMessage().contains("User"));
    }

    @Test
    public void testGetOrdersByUserId_NoOrders() {
        String username = "noorders";
        UserResponse userResponse = new UserResponse();
        userResponse.setId(2L);
        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(userResponse));
        when(orderRepository.findByUserId(2L)).thenReturn(Collections.emptyList());
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> orderService.getOrdersByUserId(username));
        assertTrue(ex.getMessage().contains("Orders"));
    }

    @Test
    public void testGetOrdersBySellerId_Success() {
        Long sellerId = 5L;
        Order order = new Order();
        order.setOrderId(1L);
        when(orderRepository.findOrdersBySellerId(sellerId)).thenReturn(List.of(order));
        List<Order> orders = orderService.getOrdersBySellerId(sellerId);
        assertEquals(1, orders.size());
    }

    @Test
    public void testGetOrdersBySellerId_NoOrders() {
        Long sellerId = 99L;
        when(orderRepository.findOrdersBySellerId(sellerId)).thenReturn(Collections.emptyList());
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> orderService.getOrdersBySellerId(sellerId));
        assertTrue(ex.getMessage().contains("Orders"));
    }
}
