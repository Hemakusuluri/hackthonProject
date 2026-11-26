package com.starlightstays.room.service;

import com.starlightstays.room.dto.PriceCalculationResponse;
import com.starlightstays.room.entity.Room;
import com.starlightstays.room.entity.SeasonalPricing;
import com.starlightstays.room.repository.SeasonalPricingRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Component
public class PricingCalculator {

    private final SeasonalPricingRepository seasonalPricingRepository;

    public PricingCalculator(SeasonalPricingRepository seasonalPricingRepository) {
        this.seasonalPricingRepository = seasonalPricingRepository;
    }

    public PriceCalculationResponse calculatePrice(Room room, LocalDate checkInDate, LocalDate checkOutDate) {
        if (checkOutDate.isBefore(checkInDate) || checkOutDate.isEqual(checkInDate)) {
            throw new IllegalArgumentException("Check-out date must be strictly after check-in date");
        }

        long numberOfNights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
        List<SeasonalPricing> seasonalRules = seasonalPricingRepository
                .findByPropertyIdAndEndDateGreaterThanEqualAndStartDateLessThanEqual(room.getPropertyId(), checkInDate, checkOutDate);

        BigDecimal total = BigDecimal.ZERO;
        List<PriceCalculationResponse.NightlyPrice> breakdown = new ArrayList<>();

        LocalDate currentDate = checkInDate;
        while (currentDate.isBefore(checkOutDate)) {
            final LocalDate date = currentDate;

            // Find applicable seasonal pricing rule with highest multiplier for this night
            SeasonalPricing appliedRule = seasonalRules.stream()
                    .filter(rule -> !date.isBefore(rule.getStartDate()) && !date.isAfter(rule.getEndDate()))
                    .max((r1, r2) -> r1.getMultiplier().compareTo(r2.getMultiplier()))
                    .orElse(null);

            BigDecimal multiplier = appliedRule != null ? appliedRule.getMultiplier() : BigDecimal.ONE;
            String seasonName = appliedRule != null ? appliedRule.getName() : "Standard Rate";

            BigDecimal nightlyPrice = room.getBasePricePerNight()
                    .multiply(multiplier)
                    .setScale(2, RoundingMode.HALF_UP);

            total = total.add(nightlyPrice);
            breakdown.add(new PriceCalculationResponse.NightlyPrice(date, room.getBasePricePerNight(), multiplier, nightlyPrice, seasonName));

            currentDate = currentDate.plusDays(1);
        }

        return new PriceCalculationResponse(
                room.getId(),
                room.getPropertyId(),
                checkInDate,
                checkOutDate,
                numberOfNights,
                room.getBasePricePerNight(),
                total.setScale(2, RoundingMode.HALF_UP),
                breakdown
        );
    }
}
