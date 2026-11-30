package com.example.maid_booking.model;

import com.example.maid_booking.model.enums.BookingStatus;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.model.enums.RecurrenceFrequency;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class Booking {
    private final String id;
    private final String customerId;
    private final String maidId;
    private final BookingType type;
    private final String serviceType;
    private BookingStatus status;
    private final List<BookingOccurrence> occurrences;
    private final LocalDateTime createdAt;
    private RecurrenceFrequency recurrenceFrequency;
    private int totalOccurrences;

    public Booking(String id, String customerId, String maidId, BookingType type, String serviceType, LocalDateTime createdAt) {
        this.id = id;
        this.customerId = customerId;
        this.maidId = maidId;
        this.type = type;
        this.serviceType = serviceType;
        this.status = BookingStatus.HELD;
        this.occurrences = new ArrayList<>();
        this.createdAt = createdAt;
        this.totalOccurrences = 0;
    }

    public void addOccurrence(BookingOccurrence occurrence) {
        this.occurrences.add(occurrence);
        this.totalOccurrences = this.occurrences.size();
    }
}
