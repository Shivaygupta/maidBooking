package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.PaymentInfo;
import com.example.maid_booking.model.enums.PaymentMethodType;
import com.example.maid_booking.strategy.PaymentMethod;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class WalletPaymentMethod implements PaymentMethod {
    @Override
    public PaymentMethodType getType() {
        return PaymentMethodType.WALLET;
    }

    @Override
    public PaymentInfo pay(double amount) {
        return new PaymentInfo("WAL-" + UUID.randomUUID(), PaymentMethodType.WALLET, amount, true);
    }

    @Override
    public PaymentInfo refund(String transactionId, double amount) {
        return new PaymentInfo("REF-" + transactionId, PaymentMethodType.WALLET, amount, true);
    }
}
