package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.BookingOccurrence;
import com.example.maid_booking.model.enums.OccurrenceStatus;
import com.example.maid_booking.strategy.CancellationPolicy;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class TimeBasedCancellationPolicy implements CancellationPolicy {
    @Override
    public double calculateRefundAmount(BookingOccurrence occurrence, LocalDateTime cancellationTime) {
        if (occurrence.getStatus() == OccurrenceStatus.CANCELLED
                || occurrence.getStatus() == OccurrenceStatus.COMPLETED
                || occurrence.getStatus() == OccurrenceStatus.FAILED) {
            return 0.0;
        }
        long hoursUntilStart = Duration.between(cancellationTime, occurrence.getTimeSlot().getStart()).toHours();
        if (hoursUntilStart >= 24) {
            return occurrence.getChargedAmount();
        } else if (hoursUntilStart >= 2) {
            return Math.round(occurrence.getChargedAmount() * 0.5 * 100.0) / 100.0;
        }
        return 0.0;
    }
}
