package com.example.maid_booking.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CancelRequest {
    private String bookingId;
    private String occurrenceId;
    private boolean cancelEntireSeries;
}
