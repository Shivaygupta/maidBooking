package com.example.maid_booking.strategy;

import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.dto.BookingRequest;
import java.util.List;

public interface BookingTypeHandler {
    com.example.maid_booking.model.enums.BookingType getType();
    List<TimeSlot> generateSlots(BookingRequest request);
    void validate(BookingRequest request);
}
