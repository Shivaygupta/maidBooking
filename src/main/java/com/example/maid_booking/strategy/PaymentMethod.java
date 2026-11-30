package com.example.maid_booking.strategy;

import com.example.maid_booking.model.PaymentInfo;
import com.example.maid_booking.model.enums.PaymentMethodType;

public interface PaymentMethod {
    PaymentMethodType getType();
    PaymentInfo pay(double amount);
    PaymentInfo refund(String transactionId, double amount);
}
