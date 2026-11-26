package com.starlightstays.room.repository;

import com.starlightstays.room.entity.SeasonalPricing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SeasonalPricingRepository extends JpaRepository<SeasonalPricing, Long> {
    List<SeasonalPricing> findByPropertyId(Long propertyId);
    List<SeasonalPricing> findByPropertyIdAndEndDateGreaterThanEqualAndStartDateLessThanEqual(Long propertyId, LocalDate start, LocalDate end);
}
