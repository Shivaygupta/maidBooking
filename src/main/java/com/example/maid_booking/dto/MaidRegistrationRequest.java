package com.example.maid_booking.dto;

import com.example.maid_booking.model.enums.Gender;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class MaidRegistrationRequest {
    private String name;
    private Gender gender;
    private String locality;
    private Set<String> skills;
    private double baseHourlyRate;
}
