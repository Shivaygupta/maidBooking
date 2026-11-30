package com.example.maid_booking.service;

import com.example.maid_booking.dto.SearchRequest;
import com.example.maid_booking.model.AvailabilityWindow;
import com.example.maid_booking.model.Booking;
import com.example.maid_booking.model.BookingOccurrence;
import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.BookingStatus;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.model.enums.Gender;
import com.example.maid_booking.model.enums.OccurrenceStatus;
import com.example.maid_booking.repository.InMemoryBookingRepository;
import com.example.maid_booking.repository.InMemoryMaidRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaidSearchServiceTest {
    private InMemoryMaidRepository maidRepository;
    private InMemoryBookingRepository bookingRepository;
    private MaidSearchService searchService;

    @BeforeEach
    void setUp() {
        maidRepository = new InMemoryMaidRepository();
        bookingRepository = new InMemoryBookingRepository();
        searchService = new MaidSearchService(maidRepository, bookingRepository);

        Maid maid1 = new Maid("m1", "Mansi", Gender.FEMALE, "Koramangala", Set.of("CLEANING", "COOKING"), 250.0);
        maid1.updateRating(4.8);
        maid1.addAvailabilityWindow(new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)));

        Maid maid2 = new Maid("m2", "Ramesh", Gender.MALE, "Koramangala", Set.of("CLEANING"), 200.0);
        maid2.updateRating(4.2);
        maid2.addAvailabilityWindow(new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)));

        Maid maid3 = new Maid("m3", "Renu", Gender.FEMALE, "Indiranagar", Set.of("COOKING"), 300.0);
        maid3.updateRating(4.9);
        maid3.addAvailabilityWindow(new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)));

        maidRepository.save(maid1);
        maidRepository.save(maid2);
        maidRepository.save(maid3);
    }

    @Test
    void shouldFilterByMultipleCriteriaAndExcludeBookedMaids() {
        Booking existing = new Booking("b1", "c1", "m1", BookingType.SCHEDULED, "CLEANING", LocalDateTime.now());
        existing.setStatus(BookingStatus.CONFIRMED);
        BookingOccurrence occ = new BookingOccurrence("o1",
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 10, 0), LocalDateTime.of(2026, 12, 7, 11, 0)),
                250.0);
        occ.setStatus(OccurrenceStatus.CONFIRMED);
        existing.addOccurrence(occ);
        bookingRepository.save(existing);

        SearchRequest request = new SearchRequest();
        request.setLocality("Koramangala");
        request.setServiceType("CLEANING");
        request.setMinRating(4.0);
        request.setMaxPrice(260.0);
        request.setAvailableFrom(LocalDateTime.of(2026, 12, 7, 10, 0));
        request.setAvailableTo(LocalDateTime.of(2026, 12, 7, 11, 0));

        List<Maid> results = searchService.search(request);
        assertEquals(1, results.size());
        assertEquals("m2", results.get(0).getId());
    }
}
