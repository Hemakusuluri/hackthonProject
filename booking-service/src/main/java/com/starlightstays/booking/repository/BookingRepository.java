package com.starlightstays.booking.repository;

import com.starlightstays.booking.entity.Booking;
import com.starlightstays.booking.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    List<Booking> findByUserId(Long userId);

    Page<Booking> findByPropertyId(Long propertyId, Pageable pageable);

    Optional<Booking> findByBookingReference(String bookingReference);

    // Overlap check: existing.checkIn < new.checkOut AND existing.checkOut > new.checkIn AND status = CONFIRMED
    @Query("SELECT b FROM Booking b WHERE b.roomId = :roomId AND b.status = 'CONFIRMED' " +
           "AND b.checkInDate < :checkOut AND b.checkOutDate > :checkIn")
    List<Booking> findOverlappingBookings(@Param("roomId") Long roomId,
                                          @Param("checkIn") LocalDate checkIn,
                                          @Param("checkOut") LocalDate checkOut);

    // Overlap check excluding a specific booking (for modify dates)
    @Query("SELECT b FROM Booking b WHERE b.roomId = :roomId AND b.status = 'CONFIRMED' " +
           "AND b.id <> :excludeId " +
           "AND b.checkInDate < :checkOut AND b.checkOutDate > :checkIn")
    List<Booking> findOverlappingBookingsExcluding(@Param("roomId") Long roomId,
                                                    @Param("checkIn") LocalDate checkIn,
                                                    @Param("checkOut") LocalDate checkOut,
                                                    @Param("excludeId") Long excludeId);

    // Idempotency check
    @Query("SELECT b FROM Booking b WHERE b.userId = :userId AND b.roomId = :roomId " +
           "AND b.checkInDate = :checkIn AND b.checkOutDate = :checkOut AND b.status = 'CONFIRMED'")
    Optional<Booking> findDuplicateBooking(@Param("userId") Long userId,
                                            @Param("roomId") Long roomId,
                                            @Param("checkIn") LocalDate checkIn,
                                            @Param("checkOut") LocalDate checkOut);

    // For scheduler: past CONFIRMED bookings to mark as COMPLETED
    @Query("SELECT b FROM Booking b WHERE b.checkOutDate <= :today AND b.status = 'CONFIRMED'")
    List<Booking> findBookingsToComplete(@Param("today") LocalDate today);

    // Advisory lock
    @Query(value = "SELECT pg_advisory_xact_lock(:roomId)", nativeQuery = true)
    void acquireAdvisoryLock(@Param("roomId") Long roomId);

    // Reports
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.propertyId = :propertyId " +
           "AND b.status IN ('CONFIRMED', 'COMPLETED') " +
           "AND b.checkInDate < :to AND b.checkOutDate > :from")
    long countOccupiedBookings(@Param("propertyId") Long propertyId,
                                @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    @Query("SELECT SUM(b.totalAmount) FROM Booking b WHERE b.status IN ('CONFIRMED', 'COMPLETED') " +
           "AND b.createdAt >= :from AND b.createdAt < :to")
    java.math.BigDecimal sumRevenueByDateRange(@Param("from") java.time.LocalDateTime from,
                                                @Param("to") java.time.LocalDateTime to);

    @Query("SELECT SUM(b.cancellationCharge) FROM Booking b WHERE b.status = 'CANCELLED' " +
           "AND b.cancelledAt >= :from AND b.cancelledAt < :to")
    java.math.BigDecimal sumCancellationChargesByDateRange(@Param("from") java.time.LocalDateTime from,
                                                            @Param("to") java.time.LocalDateTime to);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.status IN ('CONFIRMED', 'COMPLETED') " +
           "AND b.createdAt >= :from AND b.createdAt < :to")
    long countBookingsByDateRange(@Param("from") java.time.LocalDateTime from,
                                   @Param("to") java.time.LocalDateTime to);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.status = 'CANCELLED' " +
           "AND b.cancelledAt >= :from AND b.cancelledAt < :to")
    long countCancelledByDateRange(@Param("from") java.time.LocalDateTime from,
                                    @Param("to") java.time.LocalDateTime to);

    // Count by room for occupancy computation
    @Query("SELECT b FROM Booking b WHERE b.propertyId = :propertyId " +
           "AND b.status IN ('CONFIRMED', 'COMPLETED') " +
           "AND b.checkInDate < :to AND b.checkOutDate > :from")
    List<Booking> findOccupiedBookings(@Param("propertyId") Long propertyId,
                                        @Param("from") LocalDate from,
                                        @Param("to") LocalDate to);
}
