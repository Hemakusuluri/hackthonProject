package com.starlightstays.booking.service;

import com.starlightstays.booking.client.PriceCalculationResponse;
import com.starlightstays.booking.client.RoomResponse;
import com.starlightstays.booking.client.RoomServiceClient;
import com.starlightstays.booking.dto.BookingRequest;
import com.starlightstays.booking.dto.BookingResponse;
import com.starlightstays.booking.dto.CancellationResponse;
import com.starlightstays.booking.dto.ModifyDatesRequest;
import com.starlightstays.booking.entity.Booking;
import com.starlightstays.booking.entity.BookingStatus;
import com.starlightstays.booking.exception.BadRequestException;
import com.starlightstays.booking.exception.ConflictException;
import com.starlightstays.booking.exception.ForbiddenException;
import com.starlightstays.booking.exception.ServiceUnavailableException;
import com.starlightstays.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomServiceClient roomServiceClient;

    @InjectMocks
    private BookingService bookingService;

    private RoomResponse activeRoom;
    private PriceCalculationResponse priceResp;

    @BeforeEach
    void setUp() {
        activeRoom = new RoomResponse();
        activeRoom.setId(1L);
        activeRoom.setPropertyId(1L);
        activeRoom.setRoomNumber("101");
        activeRoom.setType("STANDARD");
        activeRoom.setCapacity(2);
        activeRoom.setBasePricePerNight(new BigDecimal("5000"));
        activeRoom.setStatus("ACTIVE");

        priceResp = new PriceCalculationResponse();
        priceResp.setRoomId(1L);
        priceResp.setTotalPrice(new BigDecimal("10000"));
        priceResp.setTotalNights(2);
    }

    // ===== VALID BOOKING =====

    @Test
    void createBooking_success() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(2), LocalDate.now().plusDays(4));

        when(roomServiceClient.getRoomById(1L)).thenReturn(activeRoom);
        when(roomServiceClient.getRoomPrice(eq(1L), any(), any())).thenReturn(priceResp);
        doNothing().when(bookingRepository).acquireAdvisoryLock(1L);
        when(bookingRepository.findDuplicateBooking(any(), any(), any(), any())).thenReturn(Optional.empty());
        when(bookingRepository.findOverlappingBookings(any(), any(), any())).thenReturn(Collections.emptyList());
        when(bookingRepository.save(any())).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(1L);
            b.setCreatedAt(LocalDateTime.now());
            return b;
        });

        BookingResponse resp = bookingService.createBooking(req, 10L);
        assertNotNull(resp);
        assertEquals(BookingStatus.CONFIRMED, resp.getStatus());
        assertEquals(new BigDecimal("10000"), resp.getTotalAmount());
    }

    // ===== OVERLAP REJECTION =====

    @Test
    void createBooking_overlap_throwsConflict() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(2), LocalDate.now().plusDays(4));

        when(roomServiceClient.getRoomById(1L)).thenReturn(activeRoom);
        when(roomServiceClient.getRoomPrice(any(), any(), any())).thenReturn(priceResp);
        doNothing().when(bookingRepository).acquireAdvisoryLock(1L);
        when(bookingRepository.findDuplicateBooking(any(), any(), any(), any())).thenReturn(Optional.empty());

        Booking conflicting = new Booking();
        conflicting.setId(99L);
        when(bookingRepository.findOverlappingBookings(any(), any(), any())).thenReturn(List.of(conflicting));

        assertThrows(ConflictException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== IDEMPOTENCY CHECK =====

    @Test
    void createBooking_duplicate_throwsConflict() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(2), LocalDate.now().plusDays(4));

        when(roomServiceClient.getRoomById(1L)).thenReturn(activeRoom);
        when(roomServiceClient.getRoomPrice(any(), any(), any())).thenReturn(priceResp);
        doNothing().when(bookingRepository).acquireAdvisoryLock(1L);

        Booking existing = new Booking();
        existing.setBookingReference("SL12345");
        when(bookingRepository.findDuplicateBooking(any(), any(), any(), any())).thenReturn(Optional.of(existing));

        assertThrows(ConflictException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== BACK-TO-BACK BOOKINGS (must be ALLOWED) =====

    @Test
    void createBooking_backToBack_allowed() {
        // checkOut of previous = checkIn of this => no overlap (strict < / >)
        // Overlap condition: existing.checkIn < new.checkOut AND existing.checkOut > new.checkIn
        // If existing.checkOut = new.checkIn => existing.checkOut > new.checkIn is FALSE => no overlap
        LocalDate checkIn = LocalDate.now().plusDays(4);
        LocalDate checkOut = LocalDate.now().plusDays(6);
        BookingRequest req = makeRequest(checkIn, checkOut);

        when(roomServiceClient.getRoomById(1L)).thenReturn(activeRoom);
        when(roomServiceClient.getRoomPrice(any(), any(), any())).thenReturn(priceResp);
        doNothing().when(bookingRepository).acquireAdvisoryLock(1L);
        when(bookingRepository.findDuplicateBooking(any(), any(), any(), any())).thenReturn(Optional.empty());
        // Repository returns empty (repo already implements the strict overlap logic)
        when(bookingRepository.findOverlappingBookings(any(), any(), any())).thenReturn(Collections.emptyList());
        when(bookingRepository.save(any())).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(2L);
            b.setCreatedAt(LocalDateTime.now());
            return b;
        });

        BookingResponse resp = bookingService.createBooking(req, 11L);
        assertNotNull(resp);
        assertEquals(BookingStatus.CONFIRMED, resp.getStatus());
    }

    // ===== MAX STAY EXCEEDED =====

    @Test
    void createBooking_exceedsMaxStay_throwsBadRequest() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(1), LocalDate.now().plusDays(32));
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== ROOM NOT ACTIVE =====

    @Test
    void createBooking_roomNotActive_throwsBadRequest() {
        activeRoom.setStatus("MAINTENANCE");
        BookingRequest req = makeRequest(LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        when(roomServiceClient.getRoomById(1L)).thenReturn(activeRoom);
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== CAPACITY EXCEEDED =====

    @Test
    void createBooking_capacityExceeded_throwsBadRequest() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        req.setGuests(10); // room capacity = 2
        when(roomServiceClient.getRoomById(1L)).thenReturn(activeRoom);
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== ROOM SERVICE DOWN =====

    @Test
    void createBooking_roomServiceDown_throws503() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        when(roomServiceClient.getRoomById(1L)).thenThrow(new ServiceUnavailableException("Room service down"));
        assertThrows(ServiceUnavailableException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== CANCELLATION: FREE (> 48h) =====

    @Test
    void cancelBooking_moreThan48h_noCharge() {
        Booking booking = makeConfirmedBooking(1L, LocalDate.now().plusDays(10)); // 10 days away
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenReturn(booking);

        CancellationResponse resp = bookingService.cancelBooking(1L, 10L, "USER");
        assertEquals(BigDecimal.ZERO, resp.getCancellationCharge());
        assertEquals(new BigDecimal("10000.00"), resp.getRefundAmount());
    }

    // ===== CANCELLATION: 50% CHARGE (<= 48h) =====

    @Test
    void cancelBooking_within48h_fiftyPercentCharge() {
        Booking booking = makeConfirmedBooking(1L, LocalDate.now().plusDays(1)); // 1 day away = < 48h
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenReturn(booking);

        CancellationResponse resp = bookingService.cancelBooking(1L, 10L, "USER");
        assertEquals(new BigDecimal("5000.00"), resp.getCancellationCharge());
        assertEquals(new BigDecimal("5000.00"), resp.getRefundAmount());
    }

    // ===== CANCEL ALREADY CANCELLED =====

    @Test
    void cancelBooking_alreadyCancelled_throwsBadRequest() {
        Booking booking = makeConfirmedBooking(1L, LocalDate.now().plusDays(5));
        booking.setStatus(BookingStatus.CANCELLED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThrows(BadRequestException.class, () -> bookingService.cancelBooking(1L, 10L, "USER"));
    }

    // ===== CANCEL COMPLETED =====

    @Test
    void cancelBooking_completed_throwsBadRequest() {
        Booking booking = makeConfirmedBooking(1L, LocalDate.now().plusDays(5));
        booking.setStatus(BookingStatus.COMPLETED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThrows(BadRequestException.class, () -> bookingService.cancelBooking(1L, 10L, "USER"));
    }

    // ===== CANCEL FORBIDDEN =====

    @Test
    void cancelBooking_notOwner_throwsForbidden() {
        Booking booking = makeConfirmedBooking(1L, LocalDate.now().plusDays(5));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        // userId=99 but booking.userId=10
        assertThrows(ForbiddenException.class, () -> bookingService.cancelBooking(1L, 99L, "USER"));
    }

    // ===== PAST DATE BOOKING REJECTED =====

    @Test
    void createBooking_pastCheckIn_throwsBadRequest() {
        BookingRequest req = makeRequest(LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== CHECKOUT NOT AFTER CHECKIN =====

    @Test
    void createBooking_checkOutBeforeCheckIn_throwsBadRequest() {
        BookingRequest req = makeRequest(LocalDate.now().plusDays(5), LocalDate.now().plusDays(2));
        assertThrows(BadRequestException.class, () -> bookingService.createBooking(req, 10L));
    }

    // ===== HELPERS =====

    private BookingRequest makeRequest(LocalDate checkIn, LocalDate checkOut) {
        BookingRequest req = new BookingRequest();
        req.setRoomId(1L);
        req.setCheckInDate(checkIn);
        req.setCheckOutDate(checkOut);
        req.setGuests(2);
        return req;
    }

    private Booking makeConfirmedBooking(Long id, LocalDate checkIn) {
        Booking b = new Booking();
        b.setId(id);
        b.setUserId(10L);
        b.setRoomId(1L);
        b.setPropertyId(1L);
        b.setBookingReference("SL12345");
        b.setCheckInDate(checkIn);
        b.setCheckOutDate(checkIn.plusDays(2));
        b.setGuests(2);
        b.setTotalAmount(new BigDecimal("10000.00"));
        b.setStatus(BookingStatus.CONFIRMED);
        b.setCreatedAt(LocalDateTime.now());
        return b;
    }
}
