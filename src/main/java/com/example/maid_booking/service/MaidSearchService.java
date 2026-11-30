package com.example.maid_booking.service;

import com.example.maid_booking.dto.SearchRequest;
import com.example.maid_booking.model.Booking;
import com.example.maid_booking.model.BookingOccurrence;
import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.repository.BookingRepository;
import com.example.maid_booking.repository.MaidRepository;
import com.example.maid_booking.strategy.SearchFilter;
import com.example.maid_booking.strategy.impl.GenderFilter;
import com.example.maid_booking.strategy.impl.LocalityFilter;
import com.example.maid_booking.strategy.impl.PriceFilter;
import com.example.maid_booking.strategy.impl.RatingFilter;
import com.example.maid_booking.strategy.impl.ServiceTypeFilter;
import com.example.maid_booking.strategy.impl.TimeAvailabilityFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MaidSearchService {
    private final MaidRepository maidRepository;
    private final BookingRepository bookingRepository;

    public List<Maid> search(SearchRequest request) {
        List<SearchFilter> filters = buildFilters(request);
        return searchWithFilters(filters);
    }

    public List<Maid> searchWithFilters(List<SearchFilter> filters) {
        return maidRepository.findAll().stream()
                .filter(maid -> filters.stream().allMatch(filter -> filter.matches(maid)))
                .toList();
    }

    private List<SearchFilter> buildFilters(SearchRequest request) {
        List<SearchFilter> filters = new ArrayList<>();
        if (request.getLocality() != null && !request.getLocality().isBlank()) {
            filters.add(new LocalityFilter(request.getLocality()));
        }
        if (request.getServiceType() != null && !request.getServiceType().isBlank()) {
            filters.add(new ServiceTypeFilter(request.getServiceType()));
        }
        if (request.getMinRating() != null) {
            filters.add(new RatingFilter(request.getMinRating()));
        }
        if (request.getMaxPrice() != null) {
            filters.add(new PriceFilter(request.getMaxPrice()));
        }
        if (request.getGender() != null) {
            filters.add(new GenderFilter(request.getGender()));
        }
        if (request.getAvailableFrom() != null && request.getAvailableTo() != null) {
            TimeSlot requestedSlot = new TimeSlot(request.getAvailableFrom(), request.getAvailableTo());
            Map<String, List<TimeSlot>> occupied = collectOccupiedSlots();
            filters.add(new TimeAvailabilityFilter(requestedSlot, occupied));
        }
        return filters;
    }

    private Map<String, List<TimeSlot>> collectOccupiedSlots() {
        Map<String, List<TimeSlot>> occupied = new HashMap<>();
        for (Booking booking : bookingRepository.findAll()) {
            List<TimeSlot> slots = occupied.computeIfAbsent(booking.getMaidId(), k -> new ArrayList<>());
            for (BookingOccurrence occ : booking.getOccurrences()) {
                if (occ.isBlockingSlot()) {
                    slots.add(occ.getTimeSlot());
                }
            }
        }
        return occupied;
    }
}
