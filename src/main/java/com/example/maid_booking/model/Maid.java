package com.example.maid_booking.model;

import com.example.maid_booking.model.enums.Gender;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
public class Maid {
    private String id;
    private String name;
    private Gender gender;
    private String locality;
    private Set<String> skills;
    private double baseHourlyRate;
    private double rating;
    private int totalRatings;
    private List<AvailabilityWindow> availabilityWindows;

    public Maid(String id, String name, Gender gender, String locality, Set<String> skills, double baseHourlyRate) {
        this.id = id;
        this.name = name;
        this.gender = gender;
        this.locality = locality;
        this.skills = skills != null ? new HashSet<>(skills) : new HashSet<>();
        this.baseHourlyRate = baseHourlyRate;
        this.rating = 0.0;
        this.totalRatings = 0;
        this.availabilityWindows = new ArrayList<>();
    }

    public void addAvailabilityWindow(AvailabilityWindow window) {
        this.availabilityWindows.add(window);
    }

    public void updateRating(double newRating) {
        this.rating = ((this.rating * this.totalRatings) + newRating) / (this.totalRatings + 1);
        this.totalRatings++;
    }

    public boolean isAvailableFor(TimeSlot slot) {
        return availabilityWindows.stream().anyMatch(window -> window.contains(slot));
    }
}
