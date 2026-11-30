package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.dto.BookingRequest;
import com.example.maid_booking.exception.ValidationException;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.strategy.BookingTypeHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class InstantBookingHandler implements BookingTypeHandler {
    private final Clock clock;

    @Override
    public BookingType getType() {
        return BookingType.INSTANT;
    }

    @Override
    public void validate(BookingRequest request) {
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new ValidationException("Start and end time are required");
        }
        if (!request.getStartTime().isBefore(request.getEndTime())) {
            throw new ValidationException("Start time must be before end time");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (request.getStartTime().isBefore(now.minusMinutes(5))) {
            throw new ValidationException("Instant booking cannot start in the past");
        }
        if (Duration.between(now, request.getStartTime()).toMinutes() > 120) {
            throw new ValidationException("Instant booking must start within 2 hours of current time");
        }
    }

    @Override
    public List<TimeSlot> generateSlots(BookingRequest request) {
        return List.of(new TimeSlot(request.getStartTime(), request.getEndTime()));
    }
}
