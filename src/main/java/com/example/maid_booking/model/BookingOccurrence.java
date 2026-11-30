package com.example.maid_booking.model;

import com.example.maid_booking.model.enums.OccurrenceStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookingOccurrence {
    private final String id;
    private final TimeSlot timeSlot;
    private OccurrenceStatus status;
    private PaymentInfo paymentInfo;
    private final double chargedAmount;
    private double refundedAmount;

    public BookingOccurrence(String id, TimeSlot timeSlot, double chargedAmount) {
        this.id = id;
        this.timeSlot = timeSlot;
        this.chargedAmount = chargedAmount;
        this.status = OccurrenceStatus.HELD;
        this.refundedAmount = 0.0;
    }

    public boolean isBlockingSlot() {
        return status == OccurrenceStatus.HELD
                || status == OccurrenceStatus.PENDING_PAYMENT
                || status == OccurrenceStatus.CONFIRMED;
    }
}
