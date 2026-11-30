package com.example.maid_booking.strategy;

import com.example.maid_booking.model.BookingOccurrence;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.OccurrenceStatus;
import com.example.maid_booking.strategy.impl.TimeBasedCancellationPolicy;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrategyUnitTest {
    @Test
    void shouldCalculateRefundTiersCorrectly() {
        TimeBasedCancellationPolicy policy = new TimeBasedCancellationPolicy();
        LocalDateTime slotStart = LocalDateTime.of(2026, 12, 10, 10, 0);
        BookingOccurrence occ = new BookingOccurrence("o1", new TimeSlot(slotStart, slotStart.plusHours(1)), 200.0);
        occ.setStatus(OccurrenceStatus.CONFIRMED);

        assertEquals(200.0, policy.calculateRefundAmount(occ, slotStart.minusHours(25)));
        assertEquals(100.0, policy.calculateRefundAmount(occ, slotStart.minusHours(5)));
        assertEquals(0.0, policy.calculateRefundAmount(occ, slotStart.minusHours(1)));
    }

    @Test
    void shouldHandleHalfOpenTimeSlotOverlap() {
        TimeSlot first = new TimeSlot(LocalDateTime.of(2026, 12, 10, 10, 0), LocalDateTime.of(2026, 12, 10, 11, 0));
        TimeSlot adjacent = new TimeSlot(LocalDateTime.of(2026, 12, 10, 11, 0), LocalDateTime.of(2026, 12, 10, 12, 0));
        TimeSlot overlapping = new TimeSlot(LocalDateTime.of(2026, 12, 10, 10, 30), LocalDateTime.of(2026, 12, 10, 11, 30));

        assertFalse(first.overlapsWith(adjacent));
        assertTrue(first.overlapsWith(overlapping));
    }
}
