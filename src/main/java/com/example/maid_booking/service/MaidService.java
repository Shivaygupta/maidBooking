package com.example.maid_booking.service;

import com.example.maid_booking.dto.AvailabilityWindowRequest;
import com.example.maid_booking.dto.MaidRegistrationRequest;
import com.example.maid_booking.exception.ResourceNotFoundException;
import com.example.maid_booking.exception.ValidationException;
import com.example.maid_booking.model.AvailabilityWindow;
import com.example.maid_booking.model.Maid;
import com.example.maid_booking.repository.MaidRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MaidService {
    private final MaidRepository maidRepository;

    public Maid registerMaid(MaidRegistrationRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new ValidationException("Maid name is required");
        }
        if (request.getSkills() == null || request.getSkills().isEmpty()) {
            throw new ValidationException("At least one skill is required");
        }
        if (request.getBaseHourlyRate() <= 0) {
            throw new ValidationException("Base hourly rate must be positive");
        }
        String id = UUID.randomUUID().toString();
        Maid maid = new Maid(
                id,
                request.getName(),
                request.getGender(),
                request.getLocality(),
                request.getSkills(),
                request.getBaseHourlyRate()
        );
        return maidRepository.save(maid);
    }

    public Maid addAvailabilityWindow(String maidId, AvailabilityWindowRequest request) {
        Maid maid = getMaid(maidId);
        AvailabilityWindow window = new AvailabilityWindow(
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime()
        );
        maid.addAvailabilityWindow(window);
        return maidRepository.save(maid);
    }

    public Maid getMaid(String maidId) {
        return maidRepository.findById(maidId)
                .orElseThrow(() -> new ResourceNotFoundException("Maid not found: " + maidId));
    }

    public List<Maid> getAllMaids() {
        return maidRepository.findAll();
    }
}
