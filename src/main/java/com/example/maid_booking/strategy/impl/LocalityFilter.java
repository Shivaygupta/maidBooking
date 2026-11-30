package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.strategy.SearchFilter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class LocalityFilter implements SearchFilter {
    private final String locality;

    @Override
    public boolean matches(Maid maid) {
        return maid.getLocality() != null && maid.getLocality().equalsIgnoreCase(locality);
    }
}
