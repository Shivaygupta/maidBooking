package com.example.maid_booking.model;

import com.example.maid_booking.model.enums.PaymentMethodType;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class PaymentInfo {
    private String transactionId;
    private PaymentMethodType method;
    private double amount;
    private boolean success;
}
