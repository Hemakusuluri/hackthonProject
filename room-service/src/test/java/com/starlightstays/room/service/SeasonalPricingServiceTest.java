package com.starlightstays.room.service;

import com.starlightstays.room.dto.SeasonalPricingRequest;
import com.starlightstays.room.dto.SeasonalPricingResponse;
import com.starlightstays.room.entity.SeasonalPricing;
import com.starlightstays.room.exception.BadRequestException;
import com.starlightstays.room.exception.ForbiddenException;
import com.starlightstays.room.repository.PropertyRepository;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeasonalPricingServiceTest {

    @Mock
    private SeasonalPricingRepository seasonalPricingRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private SeasonalPricingService seasonalPricingService;

    private SeasonalPricing sampleRule;

    @BeforeEach
    void setUp() {
        sampleRule = new SeasonalPricing(1L, 10L, "Summer Fest", LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), new BigDecimal("1.30"));
    }

    @Test
    @DisplayName("Admin can create seasonal pricing rule")
    void testAdminCreateRule() {
        SeasonalPricingRequest request = new SeasonalPricingRequest();
        request.setPropertyId(10L);
        request.setName("Summer Fest");
        request.setStartDate(LocalDate.of(2026, 6, 1));
        request.setEndDate(LocalDate.of(2026, 6, 30));
        request.setMultiplier(new BigDecimal("1.30"));

        when(propertyRepository.existsById(10L)).thenReturn(true);
        when(seasonalPricingRepository.save(any(SeasonalPricing.class))).thenReturn(sampleRule);

        SeasonalPricingResponse response = seasonalPricingService.createRule(request, "ADMIN", null);
        assertNotNull(response);
        assertEquals("Summer Fest", response.getName());
        assertEquals(new BigDecimal("1.30"), response.getMultiplier());
    }

    @Test
    @DisplayName("Manager cannot create rule for different property")
    void testManagerCreateRuleDifferentPropertyThrowsForbidden() {
        SeasonalPricingRequest request = new SeasonalPricingRequest();
        request.setPropertyId(20L); // Manager is assigned to 10

        assertThrows(ForbiddenException.class, () -> seasonalPricingService.createRule(request, "PROPERTY_MANAGER", 10L));
    }

    @Test
    @DisplayName("End date before start date throws BadRequestException")
    void testInvalidDatesThrowsBadRequest() {
        SeasonalPricingRequest request = new SeasonalPricingRequest();
        request.setPropertyId(10L);
        request.setName("Invalid Rule");
        request.setStartDate(LocalDate.of(2026, 6, 30));
        request.setEndDate(LocalDate.of(2026, 6, 1)); // Before start date
        request.setMultiplier(new BigDecimal("1.20"));

        when(propertyRepository.existsById(10L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> seasonalPricingService.createRule(request, "ADMIN", null));
    }
}
