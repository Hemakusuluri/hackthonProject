package com.starlightstays.room.service;

import com.starlightstays.room.dto.PriceCalculationResponse;
import com.starlightstays.room.entity.Room;
import com.starlightstays.room.entity.RoomStatus;
import com.starlightstays.room.entity.RoomType;
import com.starlightstays.room.entity.SeasonalPricing;
import com.starlightstays.room.repository.SeasonalPricingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingCalculatorTest {

    @Mock
    private SeasonalPricingRepository seasonalPricingRepository;

    @InjectMocks
    private PricingCalculator pricingCalculator;

    private Room sampleRoom;

    @BeforeEach
    void setUp() {
        sampleRoom = new Room(
                1L,
                10L,
                "201",
                RoomType.DELUXE,
                2,
                new BigDecimal("100.00"),
                "Wi-Fi, AC",
                RoomStatus.ACTIVE
        );
    }

    @Test
    @DisplayName("Calculate standard price with no seasonal rules")
    void testStandardRateCalculation() {
        LocalDate checkIn = LocalDate.of(2026, 6, 1);
        LocalDate checkOut = LocalDate.of(2026, 6, 4); // 3 nights

        when(seasonalPricingRepository.findByPropertyIdAndEndDateGreaterThanEqualAndStartDateLessThanEqual(
                eq(10L), eq(checkIn), eq(checkOut))).thenReturn(Collections.emptyList());

        PriceCalculationResponse response = pricingCalculator.calculatePrice(sampleRoom, checkIn, checkOut);

        assertNotNull(response);
        assertEquals(3, response.getNumberOfNights());
        assertEquals(new BigDecimal("100.00"), response.getBasePricePerNight());
        assertEquals(new BigDecimal("300.00"), response.getTotalAmount());
        assertEquals(3, response.getNightlyBreakdown().size());
        assertEquals("Standard Rate", response.getNightlyBreakdown().get(0).getAppliedSeason());
    }

    @Test
    @DisplayName("Calculate price with seasonal 1.5x multiplier applied to all nights")
    void testFullSeasonalRateCalculation() {
        LocalDate checkIn = LocalDate.of(2026, 12, 20);
        LocalDate checkOut = LocalDate.of(2026, 12, 23); // 3 nights

        SeasonalPricing peakRule = new SeasonalPricing(
                1L,
                10L,
                "Peak Festive Season",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                new BigDecimal("1.50")
        );

        when(seasonalPricingRepository.findByPropertyIdAndEndDateGreaterThanEqualAndStartDateLessThanEqual(
                eq(10L), eq(checkIn), eq(checkOut))).thenReturn(List.of(peakRule));

        PriceCalculationResponse response = pricingCalculator.calculatePrice(sampleRoom, checkIn, checkOut);

        assertNotNull(response);
        assertEquals(3, response.getNumberOfNights());
        // 100 * 1.50 = 150 per night * 3 = 450.00
        assertEquals(new BigDecimal("450.00"), response.getTotalAmount());
        assertEquals("Peak Festive Season", response.getNightlyBreakdown().get(0).getAppliedSeason());
    }

    @Test
    @DisplayName("Calculate price with partial seasonal overlap: 2 nights standard, 2 nights peak")
    void testPartialSeasonalOverlap() {
        LocalDate checkIn = LocalDate.of(2026, 11, 29);
        LocalDate checkOut = LocalDate.of(2026, 12, 3); // 4 nights: Nov 29, Nov 30 (std), Dec 1, Dec 2 (peak)

        SeasonalPricing peakRule = new SeasonalPricing(
                1L,
                10L,
                "Peak Winter",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                new BigDecimal("1.50")
        );

        when(seasonalPricingRepository.findByPropertyIdAndEndDateGreaterThanEqualAndStartDateLessThanEqual(
                eq(10L), eq(checkIn), eq(checkOut))).thenReturn(List.of(peakRule));

        PriceCalculationResponse response = pricingCalculator.calculatePrice(sampleRoom, checkIn, checkOut);

        assertNotNull(response);
        assertEquals(4, response.getNumberOfNights());
        // Nov 29: 100, Nov 30: 100, Dec 1: 150, Dec 2: 150 => Total: 500.00
        assertEquals(new BigDecimal("500.00"), response.getTotalAmount());
        assertEquals("Standard Rate", response.getNightlyBreakdown().get(0).getAppliedSeason());
        assertEquals("Peak Winter", response.getNightlyBreakdown().get(2).getAppliedSeason());
    }

    @Test
    @DisplayName("Invalid date range where check-out is before check-in throws IllegalArgumentException")
    void testInvalidDateRange() {
        LocalDate checkIn = LocalDate.of(2026, 6, 5);
        LocalDate checkOut = LocalDate.of(2026, 6, 4);

        assertThrows(IllegalArgumentException.class, () -> pricingCalculator.calculatePrice(sampleRoom, checkIn, checkOut));
    }
}
