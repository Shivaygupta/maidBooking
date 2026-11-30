package com.example.maid_booking.dto;

import com.example.maid_booking.model.enums.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CancellationResult {
    private final String bookingId;
    private final BookingStatus bookingStatus;
    private final int cancelledOccurrences;
    private final double totalRefundAmount;
}
