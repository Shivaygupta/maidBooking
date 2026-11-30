package com.example.maid_booking.service;

import com.example.maid_booking.dto.BookingRequest;
import com.example.maid_booking.dto.CancelRequest;
import com.example.maid_booking.dto.CancellationResult;
import com.example.maid_booking.exception.BookingConflictException;
import com.example.maid_booking.exception.PaymentFailedException;
import com.example.maid_booking.exception.ResourceNotFoundException;
import com.example.maid_booking.exception.ValidationException;
import com.example.maid_booking.model.Booking;
import com.example.maid_booking.model.BookingOccurrence;
import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.PaymentInfo;
import com.example.maid_booking.model.TimeSlot;
import com.example.maid_booking.model.enums.BookingStatus;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.model.enums.OccurrenceStatus;
import com.example.maid_booking.model.enums.PaymentMethodType;
import com.example.maid_booking.repository.BookingRepository;
import com.example.maid_booking.repository.MaidRepository;
import com.example.maid_booking.strategy.BookingTypeHandler;
import com.example.maid_booking.strategy.CancellationPolicy;
import com.example.maid_booking.strategy.PaymentMethod;
import com.example.maid_booking.strategy.PricingStrategy;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BookingService {
    private final MaidRepository maidRepository;
    private final BookingRepository bookingRepository;
    private final PerMaidLockManager lockManager;
    private final PricingStrategy pricingStrategy;
    private final CancellationPolicy cancellationPolicy;
    private final Clock clock;
    private final Map<BookingType, BookingTypeHandler> bookingHandlers;
    private final Map<PaymentMethodType, PaymentMethod> paymentMethods;

    public BookingService(
            MaidRepository maidRepository,
            BookingRepository bookingRepository,
            PerMaidLockManager lockManager,
            PricingStrategy pricingStrategy,
            CancellationPolicy cancellationPolicy,
            Clock clock,
            List<BookingTypeHandler> handlers,
            List<PaymentMethod> methods
    ) {
        this.maidRepository = maidRepository;
        this.bookingRepository = bookingRepository;
        this.lockManager = lockManager;
        this.pricingStrategy = pricingStrategy;
        this.cancellationPolicy = cancellationPolicy;
        this.clock = clock;
        this.bookingHandlers = handlers.stream()
                .collect(Collectors.toMap(BookingTypeHandler::getType, Function.identity()));
        this.paymentMethods = methods.stream()
                .collect(Collectors.toMap(PaymentMethod::getType, Function.identity()));
    }

    public Booking createBooking(BookingRequest request) {
        validateBasicRequest(request);
        BookingTypeHandler handler = getHandler(request.getBookingType());
        handler.validate(request);
        PaymentMethod paymentMethod = getPaymentMethod(request.getPaymentMethodType());
        List<TimeSlot> requestedSlots = handler.generateSlots(request);

        Booking heldBooking;
        double totalAmount;
        ReentrantLock lock = lockManager.getLock(request.getMaidId());
        lock.lock();
        try {
            Maid maid = maidRepository.findById(request.getMaidId())
                    .orElseThrow(() -> new ResourceNotFoundException("Maid not found: " + request.getMaidId()));

            boolean hasSkill = maid.getSkills().stream()
                    .anyMatch(s -> s.equalsIgnoreCase(request.getServiceType()));
            if (!hasSkill) {
                throw new ValidationException("Maid does not offer service: " + request.getServiceType());
            }

            List<Booking> existingBookings = bookingRepository.findByMaidId(maid.getId());
            for (TimeSlot slot : requestedSlots) {
                if (!maid.isAvailableFor(slot)) {
                    throw new BookingConflictException("Maid is not available for slot: " + slot);
                }
                if (hasOverlap(existingBookings, slot)) {
                    throw new BookingConflictException("Slot already booked: " + slot);
                }
            }

            heldBooking = new Booking(
                    UUID.randomUUID().toString(),
                    request.getCustomerId(),
                    maid.getId(),
                    request.getBookingType(),
                    request.getServiceType(),
                    LocalDateTime.now(clock)
            );
            heldBooking.setRecurrenceFrequency(request.getRecurrenceFrequency());

            totalAmount = 0.0;
            for (TimeSlot slot : requestedSlots) {
                double price = pricingStrategy.calculatePrice(maid, slot, request.getBookingType());
                totalAmount += price;
                BookingOccurrence occ = new BookingOccurrence(UUID.randomUUID().toString(), slot, price);
                heldBooking.addOccurrence(occ);
            }
            bookingRepository.save(heldBooking);
        } finally {
            lock.unlock();
        }

        PaymentInfo paymentInfo;
        try {
            paymentInfo = paymentMethod.pay(totalAmount);
        } catch (RuntimeException ex) {
            markBookingFailed(heldBooking.getId(), request.getMaidId());
            throw new PaymentFailedException("Payment processing failed: " + ex.getMessage());
        }

        if (paymentInfo == null || !paymentInfo.isSuccess()) {
            markBookingFailed(heldBooking.getId(), request.getMaidId());
            throw new PaymentFailedException("Payment declined");
        }

        lock.lock();
        try {
            Booking booking = bookingRepository.findById(heldBooking.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + heldBooking.getId()));
            booking.setStatus(BookingStatus.CONFIRMED);
            for (BookingOccurrence occ : booking.getOccurrences()) {
                occ.setStatus(OccurrenceStatus.CONFIRMED);
                occ.setPaymentInfo(paymentInfo);
            }
            return bookingRepository.save(booking);
        } finally {
            lock.unlock();
        }
    }

    public CancellationResult cancelBooking(CancelRequest request) {
        if (request.getBookingId() == null || request.getBookingId().isBlank()) {
            throw new ValidationException("Booking ID is required");
        }
        Booking initial = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + request.getBookingId()));

        ReentrantLock lock = lockManager.getLock(initial.getMaidId());
        lock.lock();
        try {
            Booking booking = bookingRepository.findById(request.getBookingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + request.getBookingId()));

            LocalDateTime now = LocalDateTime.now(clock);
            int cancelledCount = 0;
            double totalRefund = 0.0;

            if (request.isCancelEntireSeries()) {
                for (BookingOccurrence occ : booking.getOccurrences()) {
                    if (occ.isBlockingSlot()) {
                        double refund = processOccurrenceCancellation(occ, now);
                        totalRefund += refund;
                        cancelledCount++;
                    }
                }
            } else {
                if (request.getOccurrenceId() == null || request.getOccurrenceId().isBlank()) {
                    throw new ValidationException("Occurrence ID is required for single cancellation");
                }
                BookingOccurrence target = booking.getOccurrences().stream()
                        .filter(o -> o.getId().equals(request.getOccurrenceId()))
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException("Occurrence not found: " + request.getOccurrenceId()));

                if (!target.isBlockingSlot()) {
                    throw new ValidationException("Occurrence cannot be cancelled in status: " + target.getStatus());
                }
                totalRefund = processOccurrenceCancellation(target, now);
                cancelledCount = 1;
            }

            updateBookingStatusAfterCancellation(booking);
            bookingRepository.save(booking);
            return new CancellationResult(booking.getId(), booking.getStatus(), cancelledCount, totalRefund);
        } finally {
            lock.unlock();
        }
    }

    public Booking getBooking(String bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
    }

    public List<Booking> getBookingsByCustomer(String customerId) {
        return bookingRepository.findByCustomerId(customerId);
    }

    private double processOccurrenceCancellation(BookingOccurrence occ, LocalDateTime now) {
        double refundAmount = cancellationPolicy.calculateRefundAmount(occ, now);
        if (refundAmount > 0 && occ.getPaymentInfo() != null) {
            PaymentMethod method = getPaymentMethod(occ.getPaymentInfo().getMethod());
            method.refund(occ.getPaymentInfo().getTransactionId(), refundAmount);
        }
        occ.setRefundedAmount(refundAmount);
        occ.setStatus(OccurrenceStatus.CANCELLED);
        return refundAmount;
    }

    private void updateBookingStatusAfterCancellation(Booking booking) {
        boolean anyActiveOrCompleted = booking.getOccurrences().stream()
                .anyMatch(o -> o.getStatus() == OccurrenceStatus.CONFIRMED
                        || o.getStatus() == OccurrenceStatus.HELD
                        || o.getStatus() == OccurrenceStatus.COMPLETED);
        boolean anyCancelled = booking.getOccurrences().stream()
                .anyMatch(o -> o.getStatus() == OccurrenceStatus.CANCELLED);
        if (!anyActiveOrCompleted && anyCancelled) {
            booking.setStatus(BookingStatus.CANCELLED);
        } else if (anyActiveOrCompleted && anyCancelled) {
            booking.setStatus(BookingStatus.PARTIALLY_CANCELLED);
        }
    }

    private void markBookingFailed(String bookingId, String maidId) {
        ReentrantLock lock = lockManager.getLock(maidId);
        lock.lock();
        try {
            bookingRepository.findById(bookingId).ifPresent(booking -> {
                booking.setStatus(BookingStatus.FAILED);
                for (BookingOccurrence occ : booking.getOccurrences()) {
                    occ.setStatus(OccurrenceStatus.FAILED);
                }
                bookingRepository.save(booking);
            });
        } finally {
            lock.unlock();
        }
    }

    private boolean hasOverlap(List<Booking> existingBookings, TimeSlot candidateSlot) {
        for (Booking booking : existingBookings) {
            for (BookingOccurrence occ : booking.getOccurrences()) {
                if (occ.isBlockingSlot() && occ.getTimeSlot().overlapsWith(candidateSlot)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void validateBasicRequest(BookingRequest request) {
        if (request.getCustomerId() == null || request.getCustomerId().isBlank()) {
            throw new ValidationException("Customer ID is required");
        }
        if (request.getMaidId() == null || request.getMaidId().isBlank()) {
            throw new ValidationException("Maid ID is required");
        }
        if (request.getServiceType() == null || request.getServiceType().isBlank()) {
            throw new ValidationException("Service type is required");
        }
        if (request.getBookingType() == null) {
            throw new ValidationException("Booking type is required");
        }
        if (request.getPaymentMethodType() == null) {
            throw new ValidationException("Payment method is required");
        }
    }

    private BookingTypeHandler getHandler(BookingType type) {
        BookingTypeHandler handler = bookingHandlers.get(type);
        if (handler == null) {
            throw new ValidationException("Unsupported booking type: " + type);
        }
        return handler;
    }

    private PaymentMethod getPaymentMethod(PaymentMethodType type) {
        PaymentMethod method = paymentMethods.get(type);
        if (method == null) {
            throw new ValidationException("Unsupported payment method: " + type);
        }
        return method;
    }
}
