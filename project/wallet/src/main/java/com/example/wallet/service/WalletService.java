package com.example.wallet.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.example.wallet.exceptions.APIException;
import com.example.wallet.model.Wallet;
import com.example.wallet.repository.WalletRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;


@Service
public class WalletService {

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private PaymentService paymentService;
    
    public Wallet getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseGet(() -> walletRepository.save(new Wallet(null, userId, 0.0)));
    }

    public Map<String, String> addMoneyIntent(Long userId, Double amount, String currency) {
        if (amount == null || amount <= 0) {
            throw new APIException("Amount must be greater than zero");
        }

        try {
            PaymentIntent paymentIntent = paymentService.createPaymentIntent(amount, currency);

            Map<String, String> response = new HashMap<>();
            response.put("paymentIntentId", paymentIntent.getId());
            response.put("clientSecret", paymentIntent.getClientSecret());
            response.put("userId", userId.toString());
            response.put("amount", amount.toString());

            return response;
        } catch (StripeException e) {
            throw new APIException("Stripe error: " + e.getMessage());
        }
    }
    
    public Wallet addMoneyConfirm(Long userId, String paymentIntentId) {
        try {
            PaymentIntent confirmed = paymentService.confirmPayment(paymentIntentId);

            if (!"succeeded".equals(confirmed.getStatus())) {
                throw new APIException("Payment not successful. Status: " + confirmed.getStatus());
            }

            // Stripe returns amount in cents, so convert to standard currency
            Double amountPaid = confirmed.getAmount() / 100.0;

            Wallet wallet = getWallet(userId);
            wallet.setBalance(wallet.getBalance() + amountPaid);
            return walletRepository.save(wallet);

        } catch (StripeException e) {
            throw new APIException("Stripe confirmation failed: " + e.getMessage());
        }
    }


    public Wallet removeMoney(Long userId, Double amount) {
        if (amount == null || amount <= 0) {
            throw new APIException("Amount must be greater than zero");
        }

        Wallet wallet = getWallet(userId);
        if (wallet.getBalance() < amount) {
            throw new APIException("Insufficient balance");
        }

        wallet.setBalance(wallet.getBalance() - amount);
        return walletRepository.save(wallet);
    }
}