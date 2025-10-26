package com.example.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.order.payload.WalletResponse;

@FeignClient(
    name = "wallet-service",
    url = "http://localhost:8080/wallet",
    configuration = FeignClientConfig.class
)
public interface WalletClient {

    @PostMapping("/remove")
    ResponseEntity<WalletResponse> removeMoney(
    	@RequestHeader("X-User-Id") Long userId,
        @RequestParam Double amount
    );
}