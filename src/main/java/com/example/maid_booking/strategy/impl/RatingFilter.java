package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.strategy.SearchFilter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RatingFilter implements SearchFilter {
    private final double minRating;

    @Override
    public boolean matches(Maid maid) {
        return maid.getRating() >= minRating;
    }
}
