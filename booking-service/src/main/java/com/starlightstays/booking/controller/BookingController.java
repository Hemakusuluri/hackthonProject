package com.starlightstays.booking.controller;

import com.starlightstays.booking.dto.*;
import com.starlightstays.booking.entity.BookingStatus;
import com.starlightstays.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/bookings")
@Tag(name = "Booking", description = "Reservation management endpoints")
public class BookingController {

    private static final Logger log = LoggerFactory.getLogger(BookingController.class);

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // ===== AVAILABILITY =====

    @GetMapping("/availability")
    @Operation(summary = "Check property availability")
    public ResponseEntity<List<AvailabilityResponse>> checkAvailability(
            @RequestParam Long propertyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int guests,
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(bookingService.checkPropertyAvailability(propertyId, checkIn, checkOut, guests, type));
    }

    @GetMapping("/availability/rooms/{roomId}")
    @Operation(summary = "Check availability of a single room")
    public ResponseEntity<AvailabilityResponse> checkRoomAvailability(
            @PathVariable Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(bookingService.checkRoomAvailability(roomId, checkIn, checkOut));
    }

    // ===== CREATE BOOKING =====

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new booking", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request,
                                                          Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        log.info("POST /bookings - userId={}, roomId={}, dates={}-{}", userId, request.getRoomId(),
                request.getCheckInDate(), request.getCheckOutDate());
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(request, userId));
    }

    // ===== MY BOOKINGS =====

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get my bookings", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(bookingService.getMyBookings(userId));
    }

    // ===== GET BY ID =====

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get booking by ID", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long id,
                                                           Authentication authentication,
                                                           HttpServletRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        String role = (String) request.getAttribute("USER_ROLE");
        Long managerPropertyId = (Long) request.getAttribute("USER_PROPERTY_ID");
        return ResponseEntity.ok(bookingService.getBookingById(id, userId, role, managerPropertyId));
    }

    // ===== ALL BOOKINGS (ADMIN/MANAGER) =====

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROPERTY_MANAGER')")
    @Operation(summary = "Get all bookings (admin/manager)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Page<BookingResponse>> getAllBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long propertyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication,
            HttpServletRequest request) {
        String role = (String) request.getAttribute("USER_ROLE");
        Long managerPropertyId = (Long) request.getAttribute("USER_PROPERTY_ID");
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(bookingService.getAllBookings(role, managerPropertyId, status, propertyId, fromDate, toDate, pageable));
    }

    // ===== CANCEL =====

    @PutMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cancel a booking", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<CancellationResponse> cancelBooking(@PathVariable Long id,
                                                               Authentication authentication,
                                                               HttpServletRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        String role = (String) request.getAttribute("USER_ROLE");
        return ResponseEntity.ok(bookingService.cancelBooking(id, userId, role));
    }

    // ===== MODIFY DATES (BONUS) =====

    @PutMapping("/{id}/modify-dates")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Modify booking dates", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<BookingResponse> modifyDates(@PathVariable Long id,
                                                        @Valid @RequestBody ModifyDatesRequest request,
                                                        Authentication authentication,
                                                        HttpServletRequest servletRequest) {
        Long userId = (Long) authentication.getPrincipal();
        String role = (String) servletRequest.getAttribute("USER_ROLE");
        return ResponseEntity.ok(bookingService.modifyDates(id, request, userId, role));
    }

    // ===== REPORTS =====

    @GetMapping("/reports/occupancy")
    @PreAuthorize("hasAnyRole('ADMIN','PROPERTY_MANAGER')")
    @Operation(summary = "Occupancy report", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<OccupancyReport> getOccupancyReport(
            @RequestParam Long propertyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(bookingService.getOccupancyReport(propertyId, from, to));
    }

    @GetMapping("/reports/revenue")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Revenue report", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<RevenueReport> getRevenueReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(bookingService.getRevenueReport(from, to));
    }
}
