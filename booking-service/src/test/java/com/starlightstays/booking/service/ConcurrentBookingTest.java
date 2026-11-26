package com.starlightstays.booking.service;

import com.starlightstays.booking.client.PriceCalculationResponse;
import com.starlightstays.booking.client.RoomResponse;
import com.starlightstays.booking.client.RoomServiceClient;
import com.starlightstays.booking.dto.BookingRequest;
import com.starlightstays.booking.dto.BookingResponse;
import com.starlightstays.booking.entity.Booking;
import com.starlightstays.booking.entity.BookingStatus;
import com.starlightstays.booking.exception.ConflictException;
import com.starlightstays.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Concurrency test: fires N parallel booking requests for the same room+dates.
 * Exactly ONE should succeed; all others must receive ConflictException.
 *
 * Emulates the PostgreSQL pg_advisory_xact_lock mutual exclusion in the mock:
 * - acquireAdvisoryLock blocks until the previous transaction finishes
 * - The first transaction saves the booking and releases the advisory lock
 * - Subsequent transactions acquire the advisory lock, find the overlapping booking,
 *   and release the advisory lock as they throw ConflictException.
 */
@ExtendWith(MockitoExtension.class)
class ConcurrentBookingTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomServiceClient roomServiceClient;

    @InjectMocks
    private BookingService bookingService;

    private static final int CONCURRENT_REQUESTS = 10;
    private static final Long ROOM_ID = 1L;

    @BeforeEach
    void setUp() {
        RoomResponse room = new RoomResponse();
        room.setId(ROOM_ID);
        room.setPropertyId(1L);
        room.setRoomNumber("101");
        room.setType("STANDARD");
        room.setCapacity(2);
        room.setBasePricePerNight(new BigDecimal("5000"));
        room.setStatus("ACTIVE");

        PriceCalculationResponse priceResp = new PriceCalculationResponse();
        priceResp.setRoomId(ROOM_ID);
        priceResp.setTotalPrice(new BigDecimal("10000"));

        lenient().when(roomServiceClient.getRoomById(ROOM_ID)).thenReturn(room);
        lenient().when(roomServiceClient.getRoomPrice(eq(ROOM_ID), any(), any())).thenReturn(priceResp);
    }

    @Test
    void concurrentBookings_exactlyOneSucceeds() throws InterruptedException {
        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = LocalDate.now().plusDays(5);

        AtomicInteger successCount = new AtomicInteger(0);
        List<Booking> bookedSlots = Collections.synchronizedList(new ArrayList<>());
        ReentrantLock advisoryLock = new ReentrantLock();

        // Emulate PostgreSQL advisory lock acquisition
        lenient().doAnswer(inv -> {
            advisoryLock.lock();
            return null;
        }).when(bookingRepository).acquireAdvisoryLock(ROOM_ID);

        lenient().when(bookingRepository.findDuplicateBooking(any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        // When checking overlap: if an overlap is found, release the advisory lock (simulating rollback)
        lenient().when(bookingRepository.findOverlappingBookings(eq(ROOM_ID), eq(checkIn), eq(checkOut)))
                .thenAnswer((Answer<List<Booking>>) inv -> {
                    synchronized (bookedSlots) {
                        List<Booking> copy = new ArrayList<>(bookedSlots);
                        if (!copy.isEmpty() && advisoryLock.isHeldByCurrentThread()) {
                            advisoryLock.unlock();
                        }
                        return copy;
                    }
                });

        // When saving: add to booked slots and release advisory lock (simulating commit)
        lenient().when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            synchronized (bookedSlots) {
                b.setId((long) (successCount.incrementAndGet()));
                b.setCreatedAt(LocalDateTime.now());
                bookedSlots.add(b);
            }
            if (advisoryLock.isHeldByCurrentThread()) {
                advisoryLock.unlock();
            }
            return b;
        });

        // Fire concurrent requests
        ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS);
        CountDownLatch latch = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();

        for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
            final long userId = 100L + i;
            futures.add(executor.submit(() -> {
                latch.await();
                BookingRequest req = new BookingRequest();
                req.setRoomId(ROOM_ID);
                req.setCheckInDate(checkIn);
                req.setCheckOutDate(checkOut);
                req.setGuests(1);
                try {
                    return bookingService.createBooking(req, userId);
                } catch (ConflictException e) {
                    return e;
                } catch (Exception e) {
                    if (advisoryLock.isHeldByCurrentThread()) {
                        advisoryLock.unlock();
                    }
                    return e;
                }
            }));
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);

        long successes = futures.stream().map(f -> {
            try { return f.get(); } catch (Exception e) { return e; }
        }).filter(r -> r instanceof BookingResponse).count();

        long conflicts = futures.stream().map(f -> {
            try { return f.get(); } catch (Exception e) { return e; }
        }).filter(r -> r instanceof ConflictException).count();

        System.out.println("Concurrency test: successes=" + successes + ", conflicts=" + conflicts);

        assertEquals(1, successes, "Exactly 1 booking should succeed");
        assertEquals(CONCURRENT_REQUESTS - 1, conflicts, "All other requests must be rejected with ConflictException");
    }
}
