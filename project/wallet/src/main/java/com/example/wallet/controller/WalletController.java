package com.example.wallet.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.wallet.client.UserClient;
import com.example.wallet.model.Wallet;
import com.example.wallet.service.PaymentService;
import com.example.wallet.service.WalletService;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.example.wallet.payload.UserResponse;

@RestController
@RequestMapping("/wallet")
public class WalletController {

    @Autowired
    private WalletService walletService;



    @GetMapping("/getWallet")
    public ResponseEntity<Wallet> getWallet(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(walletService.getWallet(userId));
    }

    @PostMapping("/addMoneyIntent")
    public ResponseEntity<Map<String, String>> addMoneyIntent(
    		@RequestHeader("X-User-Id") Long userId,
            @RequestParam Double amount,
            @RequestParam String currency) {

        Map<String, String> response = walletService.addMoneyIntent(userId, amount, currency);
        return ResponseEntity.ok(response);
    }
    @PostMapping("/addMoneyConfirm")
    public ResponseEntity<Wallet> addMoneyConfirm(@RequestHeader("X-User-Id") Long userId,
                                                  @RequestParam String paymentIntentId) {
        Wallet updatedWallet = walletService.addMoneyConfirm(userId, paymentIntentId);
        return ResponseEntity.ok(updatedWallet);
    }

    @PostMapping("/remove")
    public ResponseEntity<Wallet> removeMoney(@RequestHeader("X-User-Id") Long userId,
                                              @RequestParam Double amount) {
        return ResponseEntity.ok(walletService.removeMoney(userId, amount));
    }
    

    @Autowired
    private PaymentService paymentService;

    @PostMapping("/pay")
    public ResponseEntity<Map<String, String>> createPayment(@RequestParam Double amount,
            @RequestParam String currency) {
				try {
					PaymentIntent paymentIntent = paymentService.createPaymentIntent(amount, currency);
					
					Map<String, String> response = new HashMap<>();
					response.put("id", paymentIntent.getId());
					response.put("clientSecret", paymentIntent.getClientSecret());
					
					return ResponseEntity.ok(response);
				} catch (StripeException e) {
				return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
						.body(Map.of("error", "Payment failed: " + e.getMessage()));
				}
		}
    
    @PostMapping("/confirm")
    public ResponseEntity<Map<String, Object>> confirmPayment(@RequestParam String paymentIntentId) {
        try {
            PaymentIntent confirmed = paymentService.confirmPayment(paymentIntentId);

            Map<String, Object> response = new HashMap<>();
            response.put("id", confirmed.getId());
            response.put("status", confirmed.getStatus());
            response.put("amount", confirmed.getAmount());
            response.put("currency", confirmed.getCurrency());

            return ResponseEntity.ok(response);
        } catch (StripeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                 .body(Map.of("error", "Confirmation failed: " + e.getMessage()));
        }
    }
}

