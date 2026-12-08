package com.nova.bank.account.dto;

import java.math.BigDecimal;

public record BankRevenueBalanceResponse(String accountId, BigDecimal balance, String currency) {
}
