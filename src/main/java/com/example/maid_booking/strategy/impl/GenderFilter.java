package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.enums.Gender;
import com.example.maid_booking.strategy.SearchFilter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GenderFilter implements SearchFilter {
    private final Gender gender;

    @Override
    public boolean matches(Maid maid) {
        return maid.getGender() == gender;
    }
}
