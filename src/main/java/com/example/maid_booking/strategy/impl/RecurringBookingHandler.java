package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.dto.BookingRequest;
import com.example.maid_booking.exception.ValidationException;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.model.enums.RecurrenceFrequency;
import com.example.maid_booking.strategy.BookingTypeHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RecurringBookingHandler implements BookingTypeHandler {
    private final Clock clock;

    @Override
    public BookingType getType() {
        return BookingType.RECURRING;
    }

    @Override
    public void validate(BookingRequest request) {
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new ValidationException("Start and end time are required");
        }
        if (!request.getStartTime().isBefore(request.getEndTime())) {
            throw new ValidationException("Start time must be before end time");
        }
        if (request.getStartTime().isBefore(LocalDateTime.now(clock))) {
            throw new ValidationException("Recurring booking cannot start in the past");
        }
        if (request.getRecurrenceFrequency() == null) {
            throw new ValidationException("Recurrence frequency is required");
        }
        if (request.getNumberOfOccurrences() < 2 || request.getNumberOfOccurrences() > 52) {
            throw new ValidationException("Number of occurrences must be between 2 and 52");
        }
    }

    @Override
    public List<TimeSlot> generateSlots(BookingRequest request) {
        List<TimeSlot> slots = new ArrayList<>();
        LocalDateTime currentStart = request.getStartTime();
        LocalDateTime currentEnd = request.getEndTime();
        RecurrenceFrequency freq = request.getRecurrenceFrequency();

        for (int i = 0; i < request.getNumberOfOccurrences(); i++) {
            slots.add(new TimeSlot(currentStart, currentEnd));
            currentStart = advance(currentStart, freq);
            currentEnd = advance(currentEnd, freq);
        }
        return slots;
    }

    private LocalDateTime advance(LocalDateTime dateTime, RecurrenceFrequency freq) {
        return switch (freq) {
            case DAILY -> dateTime.plusDays(1);
            case WEEKLY -> dateTime.plusWeeks(1);
            case BIWEEKLY -> dateTime.plusWeeks(2);
            case MONTHLY -> dateTime.plusMonths(1);
        };
    }
}
