package com.example.maid_booking.strategy;

import com.example.maid_booking.model.Maid;

public interface SearchFilter {
    boolean matches(Maid maid);
}
