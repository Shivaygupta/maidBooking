package com.example.maid_booking.strategy;

import com.example.maid_booking.model.BookingOccurrence;
import java.time.LocalDateTime;

public interface CancellationPolicy {
    double calculateRefundAmount(BookingOccurrence occurrence, LocalDateTime cancellationTime);
}
