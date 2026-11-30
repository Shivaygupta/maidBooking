package com.example.maid_booking.repository;

import com.example.maid_booking.model.Booking;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryBookingRepository implements BookingRepository {
    private final Map<String, Booking> store = new ConcurrentHashMap<>();

    @Override
    public Booking save(Booking booking) {
        store.put(booking.getId(), booking);
        return booking;
    }

    @Override
    public Optional<Booking> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Booking> findByMaidId(String maidId) {
        return store.values().stream()
                .filter(b -> b.getMaidId().equals(maidId))
                .toList();
    }

    @Override
    public List<Booking> findByCustomerId(String customerId) {
        return store.values().stream()
                .filter(b -> b.getCustomerId().equals(customerId))
                .toList();
    }

    @Override
    public List<Booking> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void deleteById(String id) {
        store.remove(id);
    }
}
