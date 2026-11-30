package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.strategy.SearchFilter;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class TimeAvailabilityFilter implements SearchFilter {
    private final TimeSlot requestedSlot;
    private final Map<String, List<TimeSlot>> occupiedSlotsByMaid;

    @Override
    public boolean matches(Maid maid) {
        if (!maid.isAvailableFor(requestedSlot)) {
            return false;
        }
        List<TimeSlot> occupied = occupiedSlotsByMaid.getOrDefault(maid.getId(), List.of());
        return occupied.stream().noneMatch(slot -> slot.overlapsWith(requestedSlot));
    }
}
