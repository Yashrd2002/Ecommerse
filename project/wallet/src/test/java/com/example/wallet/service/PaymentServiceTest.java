package com.example.wallet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;

public class PaymentServiceTest {

    private PaymentService paymentService;

    @BeforeEach
    public void setUp() {
        paymentService = new PaymentService();
    }

    @Test
    public void testCreatePaymentIntent() throws StripeException {
        try (MockedStatic<PaymentIntent> mocked = Mockito.mockStatic(PaymentIntent.class)) {
            PaymentIntent mockIntent = mock(PaymentIntent.class);
            when(mockIntent.getId()).thenReturn("pi_test_123");

            mocked.when(() -> PaymentIntent.create(any(Map.class))).thenReturn(mockIntent);

            PaymentIntent intent = paymentService.createPaymentIntent(10.0, "usd");

            assertNotNull(intent);
            assertEquals("pi_test_123", intent.getId());
        }
    }

    @Test
    public void testConfirmPayment() throws StripeException {
        try (MockedStatic<PaymentIntent> mocked = Mockito.mockStatic(PaymentIntent.class)) {
            PaymentIntent mockIntent = mock(PaymentIntent.class);
            when(mockIntent.confirm(any(Map.class))).thenReturn(mockIntent);
            when(mockIntent.getStatus()).thenReturn("succeeded");

            mocked.when(() -> PaymentIntent.retrieve("pi_123")).thenReturn(mockIntent);

            PaymentIntent confirmedIntent = paymentService.confirmPayment("pi_123");

            assertNotNull(confirmedIntent);
            assertEquals("succeeded", confirmedIntent.getStatus());
        }
    }
}
