package com.example.maid_booking.repository;

import com.example.maid_booking.model.Booking;
import java.util.List;
import java.util.Optional;

public interface BookingRepository {
    Booking save(Booking booking);
    Optional<Booking> findById(String id);
    List<Booking> findByMaidId(String maidId);
    List<Booking> findByCustomerId(String customerId);
    List<Booking> findAll();
    void deleteById(String id);
}
