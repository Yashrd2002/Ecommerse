package com.example.order.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WalletResponse {
	private Long walletId;
    private Long userId;
    private Double balance;
    
    public WalletResponse(Double balance) {
    	this.balance=balance;
    }
}
