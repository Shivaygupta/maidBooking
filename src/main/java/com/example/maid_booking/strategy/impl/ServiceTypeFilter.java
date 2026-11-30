package com.example.maid_booking.strategy.impl;

import com.example.maid_booking.model.Maid;
import com.example.maid_booking.strategy.SearchFilter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ServiceTypeFilter implements SearchFilter {
    private final String serviceType;

    @Override
    public boolean matches(Maid maid) {
        return maid.getSkills() != null && maid.getSkills().stream()
                .anyMatch(skill -> skill.equalsIgnoreCase(serviceType));
    }
}
