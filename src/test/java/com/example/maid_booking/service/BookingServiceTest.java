package com.example.maid_booking.service;

import com.example.maid_booking.dto.BookingRequest;
import com.example.maid_booking.dto.CancelRequest;
import com.example.maid_booking.dto.CancellationResult;
import com.example.maid_booking.exception.BookingConflictException;
import com.example.maid_booking.exception.PaymentFailedException;
import com.example.maid_booking.model.AvailabilityWindow;
import com.example.maid_booking.model.Booking;
import com.example.maid_booking.model.Maid;
import com.example.maid_booking.model.PaymentInfo;
import com.example.maid_booking.model.enums.BookingStatus;
import com.example.maid_booking.model.enums.BookingType;
import com.example.maid_booking.model.enums.Gender;
import com.example.maid_booking.model.enums.OccurrenceStatus;
import com.example.maid_booking.model.enums.PaymentMethodType;
import com.example.maid_booking.model.enums.RecurrenceFrequency;
import com.example.maid_booking.repository.InMemoryBookingRepository;
import com.example.maid_booking.repository.InMemoryMaidRepository;
import com.example.maid_booking.strategy.PaymentMethod;
import com.example.maid_booking.strategy.impl.CardPaymentMethod;
import com.example.maid_booking.strategy.impl.InstantBookingHandler;
import com.example.maid_booking.strategy.impl.RecurringBookingHandler;
import com.example.maid_booking.strategy.impl.ScheduledBookingHandler;
import com.example.maid_booking.strategy.impl.StandardPricingStrategy;
import com.example.maid_booking.strategy.impl.TimeBasedCancellationPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingServiceTest {
    private InMemoryMaidRepository maidRepository;
    private InMemoryBookingRepository bookingRepository;
    private BookingService bookingService;
    private Clock fixedClock;
    private Maid maid;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneId.of("UTC"));
        maidRepository = new InMemoryMaidRepository();
        bookingRepository = new InMemoryBookingRepository();

        maid = new Maid("maid-1", "Asha", Gender.FEMALE, "Indiranagar", Set.of("CLEANING", "COOKING"), 200.0);
        for (DayOfWeek day : DayOfWeek.values()) {
            maid.addAvailabilityWindow(new AvailabilityWindow(day, LocalTime.of(8, 0), LocalTime.of(18, 0)));
        }
        maidRepository.save(maid);

        bookingService = createBookingService(new CardPaymentMethod());
    }

    private BookingService createBookingService(PaymentMethod paymentMethod) {
        return new BookingService(
                maidRepository,
                bookingRepository,
                new PerMaidLockManager(),
                new StandardPricingStrategy(),
                new TimeBasedCancellationPolicy(),
                fixedClock,
                List.of(
                        new InstantBookingHandler(fixedClock),
                        new ScheduledBookingHandler(fixedClock),
                        new RecurringBookingHandler(fixedClock)
                ),
                List.of(paymentMethod)
        );
    }

    @Test
    void shouldCreateInstantAndScheduledAdjacentBookings() {
        BookingRequest instantReq = buildRequest(
                BookingType.INSTANT,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 11, 0)
        );
        Booking instantBooking = bookingService.createBooking(instantReq);
        assertEquals(BookingStatus.CONFIRMED, instantBooking.getStatus());
        assertEquals(240.0, instantBooking.getOccurrences().get(0).getChargedAmount());

        BookingRequest adjacentReq = buildRequest(
                BookingType.SCHEDULED,
                LocalDateTime.of(2026, 12, 1, 11, 0),
                LocalDateTime.of(2026, 12, 1, 12, 0)
        );
        Booking adjacentBooking = bookingService.createBooking(adjacentReq);
        assertEquals(BookingStatus.CONFIRMED, adjacentBooking.getStatus());
        assertEquals(200.0, adjacentBooking.getOccurrences().get(0).getChargedAmount());
    }

    @Test
    void shouldCreateRecurringSeriesAndRejectAllOrNothingOnConflict() {
        BookingRequest blocker = buildRequest(
                BookingType.SCHEDULED,
                LocalDateTime.of(2026, 12, 10, 10, 0),
                LocalDateTime.of(2026, 12, 10, 11, 0)
        );
        bookingService.createBooking(blocker);

        BookingRequest recurring = buildRequest(
                BookingType.RECURRING,
                LocalDateTime.of(2026, 12, 3, 10, 0),
                LocalDateTime.of(2026, 12, 3, 11, 0)
        );
        recurring.setRecurrenceFrequency(RecurrenceFrequency.WEEKLY);
        recurring.setNumberOfOccurrences(3);

        assertThrows(BookingConflictException.class, () -> bookingService.createBooking(recurring));
        assertEquals(1, bookingRepository.findByMaidId("maid-1").size());
    }

    @Test
    void shouldPreventDoubleBookingUnderConcurrency() throws InterruptedException {
        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    BookingRequest req = buildRequest(
                            BookingType.SCHEDULED,
                            LocalDateTime.of(2026, 12, 5, 10, 0),
                            LocalDateTime.of(2026, 12, 5, 12, 0)
                    );
                    req.setCustomerId("cust-" + idx);
                    bookingService.createBooking(req);
                    successCount.incrementAndGet();
                } catch (BookingConflictException e) {
                    conflictCount.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await();
        executor.shutdown();

        assertEquals(1, successCount.get());
        assertEquals(threads - 1, conflictCount.get());
    }

    @Test
    void shouldReleaseSlotWhenPaymentFails() {
        PaymentMethod decliningMethod = new PaymentMethod() {
            @Override
            public PaymentMethodType getType() {
                return PaymentMethodType.CARD;
            }

            @Override
            public PaymentInfo pay(double amount) {
                return new PaymentInfo("FAIL-1", PaymentMethodType.CARD, amount, false);
            }

            @Override
            public PaymentInfo refund(String transactionId, double amount) {
                return null;
            }
        };

        BookingService failingService = createBookingService(decliningMethod);
        BookingRequest req = buildRequest(
                BookingType.SCHEDULED,
                LocalDateTime.of(2026, 12, 6, 10, 0),
                LocalDateTime.of(2026, 12, 6, 11, 0)
        );

        assertThrows(PaymentFailedException.class, () -> failingService.createBooking(req));
        Booking retry = bookingService.createBooking(req);
        assertEquals(BookingStatus.CONFIRMED, retry.getStatus());
    }

    @Test
    void shouldCancelSingleOccurrenceAndEntireSeriesWithRefundAndFreeSlot() {
        BookingRequest recurring = buildRequest(
                BookingType.RECURRING,
                LocalDateTime.of(2026, 12, 5, 10, 0),
                LocalDateTime.of(2026, 12, 5, 11, 0)
        );
        recurring.setRecurrenceFrequency(RecurrenceFrequency.WEEKLY);
        recurring.setNumberOfOccurrences(3);
        Booking created = bookingService.createBooking(recurring);

        String firstOccId = created.getOccurrences().get(0).getId();
        CancelRequest singleCancel = new CancelRequest();
        singleCancel.setBookingId(created.getId());
        singleCancel.setOccurrenceId(firstOccId);
        singleCancel.setCancelEntireSeries(false);

        CancellationResult singleResult = bookingService.cancelBooking(singleCancel);
        assertEquals(BookingStatus.PARTIALLY_CANCELLED, singleResult.getBookingStatus());
        assertEquals(1, singleResult.getCancelledOccurrences());
        assertEquals(180.0, singleResult.getTotalRefundAmount());

        BookingRequest rebookFreedSlot = buildRequest(
                BookingType.SCHEDULED,
                LocalDateTime.of(2026, 12, 5, 10, 0),
                LocalDateTime.of(2026, 12, 5, 11, 0)
        );
        Booking rebooked = bookingService.createBooking(rebookFreedSlot);
        assertEquals(BookingStatus.CONFIRMED, rebooked.getStatus());

        CancelRequest seriesCancel = new CancelRequest();
        seriesCancel.setBookingId(created.getId());
        seriesCancel.setCancelEntireSeries(true);

        CancellationResult seriesResult = bookingService.cancelBooking(seriesCancel);
        assertEquals(BookingStatus.CANCELLED, seriesResult.getBookingStatus());
        assertEquals(2, seriesResult.getCancelledOccurrences());
        assertEquals(360.0, seriesResult.getTotalRefundAmount());
        assertEquals(OccurrenceStatus.CANCELLED, created.getOccurrences().get(1).getStatus());
        assertEquals(OccurrenceStatus.CANCELLED, created.getOccurrences().get(2).getStatus());
    }

    private BookingRequest buildRequest(BookingType type, LocalDateTime start, LocalDateTime end) {
        BookingRequest req = new BookingRequest();
        req.setCustomerId("cust-1");
        req.setMaidId("maid-1");
        req.setBookingType(type);
        req.setServiceType("CLEANING");
        req.setStartTime(start);
        req.setEndTime(end);
        req.setPaymentMethodType(PaymentMethodType.CARD);
        return req;
    }
}
