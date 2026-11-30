package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.strategy.PricingStrategy;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class StandardPricingStrategy implements PricingStrategy {
    @Override
    public double calculatePrice(Maid maid, TimeSlot slot, BookingType bookingType) {
        double hours = Duration.between(slot.getStart(), slot.getEnd()).toMinutes() / 60.0;
        double base = maid.getBaseHourlyRate() * hours;
        return switch (bookingType) {
            case INSTANT -> Math.round(base * 1.2 * 100.0) / 100.0;
            case SCHEDULED -> Math.round(base * 100.0) / 100.0;
            case RECURRING -> Math.round(base * 0.9 * 100.0) / 100.0;
        };
    }
}
