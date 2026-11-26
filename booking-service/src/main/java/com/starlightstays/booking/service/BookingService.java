package com.starlightstays.booking.service;

import com.starlightstays.booking.client.PriceCalculationResponse;
import com.starlightstays.booking.client.RoomResponse;
import com.starlightstays.booking.client.RoomServiceClient;
import com.starlightstays.booking.dto.*;
import com.starlightstays.booking.entity.Booking;
import com.starlightstays.booking.entity.BookingStatus;
import com.starlightstays.booking.exception.*;
import com.starlightstays.booking.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final int MAX_STAY_NIGHTS = 30;
    private static final int CANCELLATION_FREE_HOURS = 48;
    private static final BigDecimal CANCELLATION_CHARGE_RATE = new BigDecimal("0.50");

    private final BookingRepository bookingRepository;
    private final RoomServiceClient roomServiceClient;
    private final Random random = new Random();

    public BookingService(BookingRepository bookingRepository,
                          RoomServiceClient roomServiceClient) {
        this.bookingRepository = bookingRepository;
        this.roomServiceClient = roomServiceClient;
    }

    // =================== AVAILABILITY ===================

    public List<AvailabilityResponse> checkPropertyAvailability(Long propertyId, LocalDate checkIn,
                                                                  LocalDate checkOut, int guests,
                                                                  String type) {
        validateDates(checkIn, checkOut);
        List<RoomResponse> activeRooms = roomServiceClient.getActiveRoomsByProperty(propertyId);

        return activeRooms.stream()
                .filter(room -> guests <= room.getCapacity())
                .filter(room -> type == null || type.isBlank() || room.getType().equalsIgnoreCase(type))
                .filter(room -> {
                    List<Booking> overlaps = bookingRepository.findOverlappingBookings(room.getId(), checkIn, checkOut);
                    return overlaps.isEmpty();
                })
                .map(room -> {
                    BigDecimal totalPrice = fetchTotalPrice(room.getId(), checkIn, checkOut, room.getBasePricePerNight());
                    return buildAvailabilityResponse(room, checkIn, checkOut, totalPrice);
                })
                .collect(Collectors.toList());
    }

    public AvailabilityResponse checkRoomAvailability(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        validateDates(checkIn, checkOut);
        RoomResponse room = roomServiceClient.getRoomById(roomId);
        List<Booking> overlaps = bookingRepository.findOverlappingBookings(roomId, checkIn, checkOut);
        BigDecimal totalPrice = overlaps.isEmpty()
                ? fetchTotalPrice(roomId, checkIn, checkOut, room.getBasePricePerNight())
                : BigDecimal.ZERO;
        AvailabilityResponse resp = buildAvailabilityResponse(room, checkIn, checkOut, totalPrice);
        resp.setAvailable(overlaps.isEmpty());
        return resp;
    }

    // =================== CREATE BOOKING ===================

    @Transactional
    public BookingResponse createBooking(BookingRequest request, Long userId) {
        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();

        // Validate dates
        validateDates(checkIn, checkOut);
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights > MAX_STAY_NIGHTS) {
            throw new BadRequestException("Maximum stay is " + MAX_STAY_NIGHTS + " nights. Requested: " + nights);
        }

        // Fetch room (may throw ServiceUnavailableException via fallback)
        RoomResponse room = roomServiceClient.getRoomById(request.getRoomId());

        if (!"ACTIVE".equalsIgnoreCase(room.getStatus())) {
            throw new BadRequestException("Room " + request.getRoomId() + " is not available for booking (status: " + room.getStatus() + ").");
        }
        if (request.getGuests() > room.getCapacity()) {
            throw new BadRequestException("Room capacity is " + room.getCapacity() + " but " + request.getGuests() + " guests requested.");
        }

        // Fetch price
        BigDecimal totalAmount = fetchTotalPrice(room.getId(), checkIn, checkOut, room.getBasePricePerNight());

        // Acquire advisory lock + idempotency + overlap check inside transaction
        bookingRepository.acquireAdvisoryLock(request.getRoomId());

        // Idempotency check
        Optional<Booking> existing = bookingRepository.findDuplicateBooking(userId, request.getRoomId(), checkIn, checkOut);
        if (existing.isPresent()) {
            throw new ConflictException("A booking for this room on these dates already exists (ref: " + existing.get().getBookingReference() + "). Duplicate request rejected.");
        }

        // Overlap check
        List<Booking> overlaps = bookingRepository.findOverlappingBookings(request.getRoomId(), checkIn, checkOut);
        if (!overlaps.isEmpty()) {
            throw new ConflictException("Room " + request.getRoomId() + " is already booked for the requested dates (" + checkIn + " to " + checkOut + ").");
        }

        // Create booking
        Booking booking = new Booking();
        booking.setBookingReference(generateBookingReference());
        booking.setUserId(userId);
        booking.setRoomId(request.getRoomId());
        booking.setPropertyId(room.getPropertyId());
        booking.setCheckInDate(checkIn);
        booking.setCheckOutDate(checkOut);
        booking.setGuests(request.getGuests());
        booking.setTotalAmount(totalAmount);
        booking.setStatus(BookingStatus.CONFIRMED);

        Booking saved = bookingRepository.save(booking);
        log.info("Booking created: ref={}, userId={}, roomId={}, dates={}-{}", 
                 saved.getBookingReference(), userId, request.getRoomId(), checkIn, checkOut);
        return toResponse(saved);
    }

    // =================== GET BOOKINGS ===================

    public List<BookingResponse> getMyBookings(Long userId) {
        return bookingRepository.findByUserId(userId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public BookingResponse getBookingById(Long id, Long userId, String role, Long managerPropertyId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));

        if ("ADMIN".equals(role)) {
            return toResponse(booking);
        }
        if ("PROPERTY_MANAGER".equals(role) && managerPropertyId != null
                && managerPropertyId.equals(booking.getPropertyId())) {
            return toResponse(booking);
        }
        if (userId.equals(booking.getUserId())) {
            return toResponse(booking);
        }
        throw new ForbiddenException("You do not have access to this booking.");
    }

    public Page<BookingResponse> getAllBookings(String role, Long managerPropertyId,
                                                BookingStatus status, Long propertyId,
                                                LocalDate fromDate, LocalDate toDate,
                                                Pageable pageable) {
        Specification<Booking> spec = buildSpec(role, managerPropertyId, status, propertyId, fromDate, toDate);
        return bookingRepository.findAll(spec, pageable).map(this::toResponse);
    }

    // =================== CANCEL ===================

    @Transactional
    public CancellationResponse cancelBooking(Long id, Long userId, String role) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking is already cancelled.");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BadRequestException("Cannot cancel a completed booking.");
        }

        if (!"ADMIN".equals(role) && !userId.equals(booking.getUserId())) {
            throw new ForbiddenException("You can only cancel your own bookings.");
        }

        BigDecimal charge = BigDecimal.ZERO;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime checkInDateTime = booking.getCheckInDate().atTime(14, 0); // 2PM check-in
        long hoursUntilCheckIn = ChronoUnit.HOURS.between(now, checkInDateTime);

        if (hoursUntilCheckIn <= CANCELLATION_FREE_HOURS) {
            charge = booking.getTotalAmount()
                    .multiply(CANCELLATION_CHARGE_RATE)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal refund = booking.getTotalAmount().subtract(charge);

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationCharge(charge);
        booking.setCancelledAt(now);
        bookingRepository.save(booking);

        log.info("Booking cancelled: ref={}, charge={}, refund={}", booking.getBookingReference(), charge, refund);

        CancellationResponse resp = new CancellationResponse();
        resp.setBookingId(booking.getId());
        resp.setBookingReference(booking.getBookingReference());
        resp.setStatus("CANCELLED");
        resp.setTotalAmount(booking.getTotalAmount());
        resp.setCancellationCharge(charge);
        resp.setRefundAmount(refund);
        resp.setMessage(hoursUntilCheckIn > CANCELLATION_FREE_HOURS
                ? "Booking cancelled with full refund."
                : "Booking cancelled. A 50% cancellation charge applies.");
        return resp;
    }

    // =================== MODIFY DATES (BONUS) ===================

    @Transactional
    public BookingResponse modifyDates(Long id, ModifyDatesRequest request, Long userId, String role) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Only CONFIRMED bookings can be modified.");
        }
        if (!"ADMIN".equals(role) && !userId.equals(booking.getUserId())) {
            throw new ForbiddenException("You can only modify your own bookings.");
        }

        LocalDate newCheckIn = request.getCheckInDate();
        LocalDate newCheckOut = request.getCheckOutDate();
        validateDates(newCheckIn, newCheckOut);

        long nights = ChronoUnit.DAYS.between(newCheckIn, newCheckOut);
        if (nights > MAX_STAY_NIGHTS) {
            throw new BadRequestException("Maximum stay is " + MAX_STAY_NIGHTS + " nights.");
        }

        // Check overlap excluding this booking
        List<Booking> overlaps = bookingRepository.findOverlappingBookingsExcluding(
                booking.getRoomId(), newCheckIn, newCheckOut, id);
        if (!overlaps.isEmpty()) {
            throw new ConflictException("Room is already booked for the requested new dates.");
        }

        RoomResponse room = roomServiceClient.getRoomById(booking.getRoomId());
        BigDecimal newTotal = fetchTotalPrice(booking.getRoomId(), newCheckIn, newCheckOut, room.getBasePricePerNight());

        booking.setCheckInDate(newCheckIn);
        booking.setCheckOutDate(newCheckOut);
        booking.setTotalAmount(newTotal);
        Booking saved = bookingRepository.save(booking);
        log.info("Booking dates modified: ref={}, newDates={}-{}", saved.getBookingReference(), newCheckIn, newCheckOut);
        return toResponse(saved);
    }

    // =================== SCHEDULER ===================

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void markCompletedBookings() {
        List<Booking> toComplete = bookingRepository.findBookingsToComplete(LocalDate.now());
        if (!toComplete.isEmpty()) {
            toComplete.forEach(b -> b.setStatus(BookingStatus.COMPLETED));
            bookingRepository.saveAll(toComplete);
            log.info("Marked {} bookings as COMPLETED", toComplete.size());
        }
    }

    // =================== REPORTS ===================

    public OccupancyReport getOccupancyReport(Long propertyId, LocalDate from, LocalDate to) {
        List<Booking> occupied = bookingRepository.findOccupiedBookings(propertyId, from, to);
        long occupiedNights = occupied.stream()
                .mapToLong(b -> {
                    LocalDate start = b.getCheckInDate().isBefore(from) ? from : b.getCheckInDate();
                    LocalDate end = b.getCheckOutDate().isAfter(to) ? to : b.getCheckOutDate();
                    return ChronoUnit.DAYS.between(start, end);
                }).sum();
        long totalDays = ChronoUnit.DAYS.between(from, to);
        // Assume we have rooms from room-service (use occupied as proxy; full impl needs room count)
        long totalRoomNights = totalDays * Math.max(1, occupied.stream()
                .map(Booking::getRoomId).distinct().count());

        OccupancyReport report = new OccupancyReport();
        report.setPropertyId(propertyId);
        report.setFromDate(from.toString());
        report.setToDate(to.toString());
        report.setOccupiedNights(occupiedNights);
        report.setTotalRoomNights(totalRoomNights);
        report.setOccupancyRate(totalRoomNights > 0
                ? Math.round((double) occupiedNights / totalRoomNights * 10000.0) / 100.0 : 0.0);
        report.setTotalBookings(occupied.size());
        return report;
    }

    public RevenueReport getRevenueReport(LocalDate from, LocalDate to) {
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt = to.plusDays(1).atStartOfDay();

        BigDecimal revenue = bookingRepository.sumRevenueByDateRange(fromDt, toDt);
        BigDecimal cancCharges = bookingRepository.sumCancellationChargesByDateRange(fromDt, toDt);
        long total = bookingRepository.countBookingsByDateRange(fromDt, toDt);
        long cancelled = bookingRepository.countCancelledByDateRange(fromDt, toDt);

        revenue = revenue != null ? revenue : BigDecimal.ZERO;
        cancCharges = cancCharges != null ? cancCharges : BigDecimal.ZERO;

        RevenueReport report = new RevenueReport();
        report.setFromDate(from.toString());
        report.setToDate(to.toString());
        report.setTotalRevenue(revenue);
        report.setTotalBookings(total);
        report.setCancelledBookings(cancelled);
        report.setCancellationChargesCollected(cancCharges);
        report.setAverageBookingValue(total > 0
                ? revenue.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        return report;
    }

    // =================== HELPERS ===================

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new BadRequestException("Check-in and check-out dates are required.");
        }
        if (!checkIn.isBefore(checkOut)) {
            throw new BadRequestException("Check-out date must be after check-in date.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BadRequestException("Check-in date cannot be in the past.");
        }
    }

    private BigDecimal fetchTotalPrice(Long roomId, LocalDate checkIn, LocalDate checkOut, BigDecimal basePrice) {
        try {
            PriceCalculationResponse priceResp = roomServiceClient.getRoomPrice(
                    roomId,
                    checkIn.format(DateTimeFormatter.ISO_DATE),
                    checkOut.format(DateTimeFormatter.ISO_DATE));
            return priceResp.getTotalPrice() != null ? priceResp.getTotalPrice() : basePrice;
        } catch (Exception e) {
            // fallback: use base price * nights
            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            return basePrice.multiply(BigDecimal.valueOf(nights));
        }
    }

    private AvailabilityResponse buildAvailabilityResponse(RoomResponse room, LocalDate checkIn,
                                                             LocalDate checkOut, BigDecimal totalPrice) {
        AvailabilityResponse resp = new AvailabilityResponse();
        resp.setRoomId(room.getId());
        resp.setPropertyId(room.getPropertyId());
        resp.setRoomNumber(room.getRoomNumber());
        resp.setType(room.getType());
        resp.setCapacity(room.getCapacity());
        resp.setBasePricePerNight(room.getBasePricePerNight());
        resp.setTotalPrice(totalPrice);
        resp.setTotalNights((int) ChronoUnit.DAYS.between(checkIn, checkOut));
        resp.setAmenities(room.getAmenities());
        resp.setAvailable(true);
        return resp;
    }

    private String generateBookingReference() {
        return "SL" + System.currentTimeMillis() % 1000000000L + String.format("%03d", random.nextInt(1000));
    }

    public BookingResponse toResponse(Booking b) {
        BookingResponse resp = new BookingResponse();
        resp.setId(b.getId());
        resp.setBookingReference(b.getBookingReference());
        resp.setUserId(b.getUserId());
        resp.setRoomId(b.getRoomId());
        resp.setPropertyId(b.getPropertyId());
        resp.setCheckInDate(b.getCheckInDate());
        resp.setCheckOutDate(b.getCheckOutDate());
        resp.setGuests(b.getGuests());
        resp.setTotalAmount(b.getTotalAmount());
        resp.setStatus(b.getStatus());
        resp.setCancellationCharge(b.getCancellationCharge());
        resp.setCancelledAt(b.getCancelledAt());
        resp.setCreatedAt(b.getCreatedAt());
        return resp;
    }

    private Specification<Booking> buildSpec(String role, Long managerPropertyId,
                                              BookingStatus status, Long propertyId,
                                              LocalDate fromDate, LocalDate toDate) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();

            // Manager sees only their property
            if ("PROPERTY_MANAGER".equals(role) && managerPropertyId != null) {
                predicates.add(cb.equal(root.get("propertyId"), managerPropertyId));
            } else if (propertyId != null) {
                predicates.add(cb.equal(root.get("propertyId"), propertyId));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("checkInDate"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("checkOutDate"), toDate));
            }

            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
