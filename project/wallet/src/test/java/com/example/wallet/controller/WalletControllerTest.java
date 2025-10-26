package com.example.wallet.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;

import com.example.wallet.client.UserClient;
import com.example.wallet.model.Wallet;
import com.example.wallet.payload.UserResponse;
import com.example.wallet.service.PaymentService;
import com.example.wallet.service.WalletService;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;

public class WalletControllerTest {

    @InjectMocks
    private WalletController walletController;

    @Mock
    private WalletService walletService;

    @Mock
    private PaymentService paymentService;

    @Mock
    private UserClient userClient;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testGetWallet() {
        String username = "testuser";
        UserResponse user = new UserResponse(1L, username, "USER", "test@example.com");
        Wallet wallet = new Wallet(1L, 1L, 100.0);

        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(user));
        when(walletService.getWallet(1L)).thenReturn(wallet);

        ResponseEntity<Wallet> response = walletController.getWallet(username);
        assertEquals(100.0, response.getBody().getBalance());
    }

    @Test
    public void testAddMoneyIntent() {
        String username = "testuser";
        UserResponse user = new UserResponse(1L, username, "USER", "test@example.com");
        Map<String, String> intentData = new HashMap<>();
        intentData.put("paymentIntentId", "pi_123");
        intentData.put("clientSecret", "secret");
        intentData.put("userId", "1");
        intentData.put("amount", "50.0");

        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(user));
        when(walletService.addMoneyIntent(1L, 50.0, "usd")).thenReturn(intentData);

        ResponseEntity<?> response = walletController.addMoneyIntent(username, 50.0, "usd");
        assertEquals("pi_123", ((Map<?, ?>) response.getBody()).get("paymentIntentId"));
    }

    @Test
    public void testAddMoneyConfirm() {
        String username = "testuser";
        UserResponse user = new UserResponse(1L, username, "USER", "test@example.com");
        Wallet wallet = new Wallet(1L, 1L, 150.0);

        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(user));
        when(walletService.addMoneyConfirm(1L, "pi_123")).thenReturn(wallet);

        ResponseEntity<?> response = walletController.addMoneyConfirm(username, "pi_123");
        assertEquals(150.0, ((Wallet) response.getBody()).getBalance());
    }

    @Test
    public void testRemoveMoney() {
        String username = "testuser";
        UserResponse user = new UserResponse(1L, username, "USER", "test@example.com");
        Wallet wallet = new Wallet(1L, 1L, 50.0);

        when(userClient.getUser(username)).thenReturn(ResponseEntity.ok(user));
        when(walletService.removeMoney(1L, 50.0)).thenReturn(wallet);

        ResponseEntity<Wallet> response = walletController.removeMoney(username, 50.0);
        assertEquals(50.0, response.getBody().getBalance());
    }

    @Test
    public void testCreatePayment() throws StripeException {
        PaymentIntent intent = mock(PaymentIntent.class);
        when(intent.getId()).thenReturn("pi_123");
        when(intent.getClientSecret()).thenReturn("secret");

        when(paymentService.createPaymentIntent(100.0, "usd")).thenReturn(intent);

        ResponseEntity<?> response = walletController.createPayment(100.0, "usd");
        assertEquals("pi_123", ((Map<?, ?>) response.getBody()).get("id"));
    }

    @Test
    public void testConfirmPayment() throws StripeException {
        PaymentIntent intent = mock(PaymentIntent.class);
        when(intent.getId()).thenReturn("pi_123");
        when(intent.getStatus()).thenReturn("succeeded");
        when(intent.getAmount()).thenReturn(10000L);
        when(intent.getCurrency()).thenReturn("usd");

        when(paymentService.confirmPayment("pi_123")).thenReturn(intent);

        ResponseEntity<?> response = walletController.confirmPayment("pi_123");
        assertEquals("succeeded", ((Map<?, ?>) response.getBody()).get("status"));
    }
    
    @Test
    public void testCreatePayment_StripeException() throws StripeException {
        StripeException stripeException = mock(StripeException.class);
        when(stripeException.getMessage()).thenReturn("Stripe error");

        when(paymentService.createPaymentIntent(100.0, "usd"))
            .thenThrow(stripeException);

        ResponseEntity<?> response = walletController.createPayment(100.0, "usd");

        assertEquals(500, response.getStatusCodeValue());
        assertTrue(response.getBody().toString().contains("Payment failed"));
    }
    @Test
    public void testConfirmPayment_StripeException() throws StripeException {
        StripeException stripeException = mock(StripeException.class);
        when(stripeException.getMessage()).thenReturn("Stripe error");

        when(paymentService.confirmPayment("pi_123"))
            .thenThrow(stripeException);

        ResponseEntity<?> response = walletController.confirmPayment("pi_123");

        assertEquals(500, response.getStatusCodeValue());
        assertTrue(response.getBody().toString().contains("Confirmation failed"));
    }
}
