package com.example.maid_booking.dto;

import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.model.enums.PaymentMethodType;
import com.example.maid_booking.model.enums.RecurrenceFrequency;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class BookingRequest {
    private String customerId;
    private String maidId;
    private BookingType bookingType;
    private String serviceType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private PaymentMethodType paymentMethodType;
    private RecurrenceFrequency recurrenceFrequency;
    private int numberOfOccurrences;
}
