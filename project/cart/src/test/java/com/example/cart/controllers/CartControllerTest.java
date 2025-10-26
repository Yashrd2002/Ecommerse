package com.example.cart.controllers;

import com.example.cart.client.UserClient;
import com.example.cart.model.Cart;

import com.example.cart.payload.CartItemRequest;
import com.example.cart.payload.CartResponse;
import com.example.cart.payload.UserResponse;
import com.example.cart.service.CartService;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CartController.class)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CartService cartService;

    @MockBean
    private UserClient userClient;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testGetCart() throws Exception {
        UserResponse user = new UserResponse(1L, "testuser", "USER", "test@example.com");
        CartResponse cartResponse = new CartResponse();
        cartResponse.setUserId(1L);

        Mockito.when(userClient.getUser("testuser")).thenReturn(ResponseEntity.ok(user));
        Mockito.when(cartService.getCartResponse(1L)).thenReturn(cartResponse);

        mockMvc.perform(get("/cart/user/getCart")
                .header("X-User-Name", "testuser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1L));
    }

    @Test
    void testAddToCart() throws Exception {
        CartItemRequest request = new CartItemRequest(100L, 2);
        Cart cart = new Cart();
        cart.setUserId(1L);

        UserResponse user = new UserResponse(1L, "testuser", "USER", "test@example.com");

        Mockito.when(userClient.getUser("testuser")).thenReturn(ResponseEntity.ok(user));
        Mockito.when(cartService.addToCart(Mockito.any(), Mockito.eq(1L))).thenReturn(cart);

        mockMvc.perform(post("/cart/user/add")
                .header("X-User-Name", "testuser")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1L));
    }

    @Test
    void testRemoveItem() throws Exception {
        UserResponse user = new UserResponse(1L, "testuser", "USER", "test@example.com");

        Mockito.when(userClient.getUser("testuser")).thenReturn(ResponseEntity.ok(user));
        Mockito.doNothing().when(cartService).removeItem(1L, 100L);

        mockMvc.perform(delete("/cart/user/remove")
                .header("X-User-Name", "testuser")
                .param("productId", "100"))
                .andExpect(status().isOk())
                .andExpect(content().string("Item removed"));
    }

    @Test
    void testClearCart() throws Exception {
        UserResponse user = new UserResponse(1L, "testuser", "USER", "test@example.com");

        Mockito.when(userClient.getUser("testuser")).thenReturn(ResponseEntity.ok(user));
        Mockito.doNothing().when(cartService).clearCart(1L);

        mockMvc.perform(delete("/cart/user/clear")
                .header("X-User-Name", "testuser"))
                .andExpect(status().isOk())
                .andExpect(content().string("Cart cleared"));
    }
}
