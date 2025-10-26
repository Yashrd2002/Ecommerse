package com.example.wallet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.example.wallet.exceptions.APIException;
import com.example.wallet.model.Wallet;
import com.example.wallet.repository.WalletRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;

public class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private WalletService walletService;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testAddMoneyIntent_Success() throws StripeException {
        Long userId = 1L;
        Double amount = 100.0;
        String currency = "usd";

        PaymentIntent mockIntent = mock(PaymentIntent.class);
        when(mockIntent.getId()).thenReturn("pi_test_123");
        when(mockIntent.getClientSecret()).thenReturn("secret_abc");

        when(paymentService.createPaymentIntent(amount, currency)).thenReturn(mockIntent);

        Map<String, String> response = walletService.addMoneyIntent(userId, amount, currency);

        assertEquals("pi_test_123", response.get("paymentIntentId"));
        assertEquals("secret_abc", response.get("clientSecret"));
        assertEquals("100.0", response.get("amount"));
        assertEquals("1", response.get("userId"));
    }

    @Test
    public void testAddMoneyIntent_InvalidAmount() {
        APIException exception = assertThrows(APIException.class, () ->
                walletService.addMoneyIntent(1L, 0.0, "usd"));
        assertEquals("Amount must be greater than zero", exception.getMessage());
    }

    @Test
    public void testAddMoneyConfirm_StripeException() throws StripeException {
        StripeException stripeException = mock(StripeException.class);
        when(stripeException.getMessage()).thenReturn("Confirmation failed");

        when(paymentService.confirmPayment("pi_123"))
                .thenThrow(stripeException);

        APIException exception = assertThrows(APIException.class, () ->
                walletService.addMoneyConfirm(1L, "pi_123"));

        assertTrue(exception.getMessage().contains("Stripe confirmation failed"));
    }

    @Test
    public void testAddMoneyConfirm_Success() throws StripeException {
        Long userId = 1L;
        String paymentIntentId = "pi_123";

        PaymentIntent mockIntent = mock(PaymentIntent.class);
        when(mockIntent.getStatus()).thenReturn("succeeded");
        when(mockIntent.getAmount()).thenReturn(5000L); // $50.00

        Wallet wallet = new Wallet(1L, userId, 100.0);
        when(paymentService.confirmPayment(paymentIntentId)).thenReturn(mockIntent);
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(i -> i.getArguments()[0]);

        Wallet updatedWallet = walletService.addMoneyConfirm(userId, paymentIntentId);

        assertEquals(150.0, updatedWallet.getBalance());
    }

    @Test
    public void testAddMoneyConfirm_PaymentFailed() throws StripeException {
        PaymentIntent mockIntent = mock(PaymentIntent.class);
        when(mockIntent.getStatus()).thenReturn("requires_payment_method");

        when(paymentService.confirmPayment("pi_123")).thenReturn(mockIntent);

        APIException exception = assertThrows(APIException.class, () ->
                walletService.addMoneyConfirm(1L, "pi_123"));
        assertTrue(exception.getMessage().contains("Payment not successful"));
    }



    @Test
    public void testRemoveMoney_Success() {
        Wallet wallet = new Wallet(1L, 1L, 100.0);
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any(Wallet.class))).thenAnswer(i -> i.getArguments()[0]);

        Wallet updated = walletService.removeMoney(1L, 50.0);
        assertEquals(50.0, updated.getBalance());
    }

    @Test
    public void testRemoveMoney_InsufficientBalance() {
        Wallet wallet = new Wallet(1L, 1L, 30.0);
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));

        APIException exception = assertThrows(APIException.class, () ->
                walletService.removeMoney(1L, 50.0));
        assertEquals("Insufficient balance", exception.getMessage());
    }

    @Test
    public void testRemoveMoney_InvalidAmount() {
        APIException exception = assertThrows(APIException.class, () ->
                walletService.removeMoney(1L, 0.0));
        assertEquals("Amount must be greater than zero", exception.getMessage());
    }
}