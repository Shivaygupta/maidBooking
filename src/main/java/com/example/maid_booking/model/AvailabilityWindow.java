package com.example.maid_booking.model;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Setter
@EqualsAndHashCode
@ToString
public class AvailabilityWindow {
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;

    public AvailabilityWindow() {
    }

    public AvailabilityWindow(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        if (dayOfWeek == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException("All fields must not be null");
        }
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public boolean contains(TimeSlot slot) {
        return slot.getStart().getDayOfWeek() == dayOfWeek
                && !slot.getStart().toLocalTime().isBefore(startTime)
                && !slot.getEnd().toLocalTime().isAfter(endTime)
                && slot.getStart().toLocalDate().equals(slot.getEnd().toLocalDate());
    }
}
