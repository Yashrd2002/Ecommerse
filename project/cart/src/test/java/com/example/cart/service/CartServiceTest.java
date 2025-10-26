package com.example.cart.service;

import com.example.cart.client.ProductClient;
import com.example.cart.exception.APIException;
import com.example.cart.exception.ResourceNotFoundException;
import com.example.cart.model.Cart;
import com.example.cart.model.CartItem;
import com.example.cart.payload.CartItemRequest;
import com.example.cart.payload.CartResponse;
import com.example.cart.payload.ProductDTO;
import com.example.cart.repositories.CartItemRepository;
import com.example.cart.repositories.CartRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.http.ResponseEntity;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductClient productClient;

    @InjectMocks
    private CartService cartService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    private Cart createCart(Long userId) {
        Cart cart = new Cart();
        cart.setId(1L);
        cart.setUserId(userId);
        cart.setItems(new ArrayList<>());
        return cart;
    }

    @Test
    void testAddToCart_NewItem_Success() {
        Long userId = 1L;
        Long productId = 100L;
        CartItemRequest request = new CartItemRequest(productId, 2);

        ProductDTO productDTO = new ProductDTO();
        productDTO.setProductId(productId);
        productDTO.setQuantity(10);

        Cart cart = createCart(userId);

        when(productClient.getProductById(productId)).thenReturn(ResponseEntity.ok(productDTO));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        Cart result = cartService.addToCart(request, userId);

        assertEquals(userId, result.getUserId());
        verify(cartItemRepository, times(1)).save(any(CartItem.class));
    }

    @Test
    void testAddToCart_ExistingItem_UpdatesQuantity() {
        Long userId = 1L;
        Long productId = 100L;
        CartItemRequest request = new CartItemRequest(productId, 3);

        ProductDTO productDTO = new ProductDTO();
        productDTO.setProductId(productId);
        productDTO.setQuantity(10);

        Cart cart = createCart(userId);

        CartItem existingItem = new CartItem();
        existingItem.setId(1L);
        existingItem.setProductId(productId);
        existingItem.setQuantity(2);
        existingItem.setCart(cart);
        cart.getItems().add(existingItem);

        when(productClient.getProductById(productId)).thenReturn(ResponseEntity.ok(productDTO));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)).thenReturn(Optional.of(existingItem));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        Cart result = cartService.addToCart(request, userId);

        assertEquals(5, existingItem.getQuantity());
        verify(cartItemRepository, times(1)).save(existingItem);
    }

    @Test
    void testAddToCart_ProductNotFound_ThrowsException() {
        Long userId = 1L;
        Long productId = 100L;
        CartItemRequest request = new CartItemRequest(productId, 1);

        when(productClient.getProductById(productId)).thenThrow(new RuntimeException("Product not found"));

        assertThrows(ResourceNotFoundException.class, () -> cartService.addToCart(request, userId));
    }

    @Test
    void testAddToCart_QuantityExceedsStock_ThrowsException() {
        Long userId = 1L;
        Long productId = 100L;
        CartItemRequest request = new CartItemRequest(productId, 5);

        ProductDTO productDTO = new ProductDTO();
        productDTO.setProductId(productId);
        productDTO.setQuantity(2);

        when(productClient.getProductById(productId)).thenReturn(ResponseEntity.ok(productDTO));

        assertThrows(APIException.class, () -> cartService.addToCart(request, userId));
    }

    @Test
    void testRemoveItem_ItemExists() {
        Long userId = 1L;
        Long productId = 100L;
        Cart cart = createCart(userId);

        CartItem item = new CartItem();
        item.setId(1L);
        item.setProductId(productId);
        item.setCart(cart);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)).thenReturn(Optional.of(item));

        cartService.removeItem(userId, productId);

        verify(cartItemRepository, times(1)).delete(item);
    }

    @Test
    void testRemoveItem_ItemNotFound_ThrowsException() {
        Long userId = 1L;
        Long productId = 100L;
        Cart cart = createCart(userId);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> cartService.removeItem(userId, productId));
    }

    @Test
    void testClearCart() {
        Long userId = 1L;
        Cart cart = createCart(userId);
        cart.setItems(new ArrayList<>(List.of(new CartItem(), new CartItem())));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        cartService.clearCart(userId);

        verify(cartItemRepository, times(1)).deleteAll(anyList());
        verify(cartRepository, times(1)).save(cart);
        assertEquals(0, cart.getItems().size());
    }

    @Test
    void testGetCartResponse_Success() {
        Long userId = 1L;
        Long productId = 100L;

        Cart cart = createCart(userId);

        CartItem item = new CartItem();
        item.setId(1L);
        item.setProductId(productId);
        item.setQuantity(2);
        item.setCart(cart);
        cart.getItems().add(item);

        ProductDTO productDTO = new ProductDTO();
        productDTO.setProductId(productId);
        productDTO.setProductName("Test Product");
        productDTO.setImage("image.jpg");
        productDTO.setPrice(100.0);
        productDTO.setSpecialPrice(90.0);
        productDTO.setSellerId(10L);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productClient.getProductById(productId)).thenReturn(ResponseEntity.ok(productDTO));

        CartResponse response = cartService.getCartResponse(userId);

        assertEquals(1, response.getItems().size());
        assertEquals("Test Product", response.getItems().get(0).getProductName());
        assertEquals(2, response.getTotalQuantity());
    }
}