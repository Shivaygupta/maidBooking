package com.example.maid_booking.dto;

import com.example.maid_booking.model.enums.Gender;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SearchRequest {
    private String locality;
    private String serviceType;
    private Double minRating;
    private Double maxPrice;
    private Gender gender;
    private LocalDateTime availableFrom;
    private LocalDateTime availableTo;
}
