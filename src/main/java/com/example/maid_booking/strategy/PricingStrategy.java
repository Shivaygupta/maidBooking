package com.example.maid_booking.strategy;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.BookingType;

public interface PricingStrategy {
    double calculatePrice(Maid maid, TimeSlot slot, BookingType bookingType);
}
