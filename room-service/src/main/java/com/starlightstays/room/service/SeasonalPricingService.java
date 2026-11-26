package com.starlightstays.room.service;

import com.starlightstays.room.dto.SeasonalPricingRequest;
import com.starlightstays.room.dto.SeasonalPricingResponse;
import com.starlightstays.room.entity.SeasonalPricing;
import com.starlightstays.room.exception.BadRequestException;
import com.starlightstays.room.exception.ForbiddenException;
import com.starlightstays.room.exception.ResourceNotFoundException;
import com.starlightstays.room.repository.PropertyRepository;
import com.starlightstays.room.repository.SeasonalPricingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SeasonalPricingService {

    private final SeasonalPricingRepository seasonalPricingRepository;
    private final PropertyRepository propertyRepository;

    public SeasonalPricingService(SeasonalPricingRepository seasonalPricingRepository,
                                  PropertyRepository propertyRepository) {
        this.seasonalPricingRepository = seasonalPricingRepository;
        this.propertyRepository = propertyRepository;
    }

    public List<SeasonalPricingResponse> getPricingRulesForProperty(Long propertyId) {
        return seasonalPricingRepository.findByPropertyId(propertyId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public SeasonalPricingResponse getPricingRuleById(Long id) {
        SeasonalPricing rule = seasonalPricingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seasonal pricing rule not found with id: " + id));
        return mapToResponse(rule);
    }

    @Transactional
    public SeasonalPricingResponse createRule(SeasonalPricingRequest request, String userRole, Long userPropertyId) {
        validateManagerAccess(request.getPropertyId(), userRole, userPropertyId);

        if (!propertyRepository.existsById(request.getPropertyId())) {
            throw new ResourceNotFoundException("Property not found with id: " + request.getPropertyId());
        }

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("End date must be after or equal to start date");
        }

        SeasonalPricing rule = new SeasonalPricing(
                null,
                request.getPropertyId(),
                request.getName().trim(),
                request.getStartDate(),
                request.getEndDate(),
                request.getMultiplier()
        );

        SeasonalPricing saved = seasonalPricingRepository.save(rule);
        return mapToResponse(saved);
    }

    @Transactional
    public SeasonalPricingResponse updateRule(Long id, SeasonalPricingRequest request, String userRole, Long userPropertyId) {
        SeasonalPricing rule = seasonalPricingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seasonal pricing rule not found with id: " + id));

        validateManagerAccess(rule.getPropertyId(), userRole, userPropertyId);
        validateManagerAccess(request.getPropertyId(), userRole, userPropertyId);

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("End date must be after or equal to start date");
        }

        rule.setPropertyId(request.getPropertyId());
        rule.setName(request.getName().trim());
        rule.setStartDate(request.getStartDate());
        rule.setEndDate(request.getEndDate());
        rule.setMultiplier(request.getMultiplier());

        SeasonalPricing saved = seasonalPricingRepository.save(rule);
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteRule(Long id, String userRole, Long userPropertyId) {
        SeasonalPricing rule = seasonalPricingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seasonal pricing rule not found with id: " + id));

        validateManagerAccess(rule.getPropertyId(), userRole, userPropertyId);
        seasonalPricingRepository.delete(rule);
    }

    private void validateManagerAccess(Long propertyId, String userRole, Long userPropertyId) {
        if ("ADMIN".equals(userRole)) {
            return;
        }
        if ("PROPERTY_MANAGER".equals(userRole)) {
            if (userPropertyId == null || !userPropertyId.equals(propertyId)) {
                throw new ForbiddenException("Property managers can only manage seasonal pricing for their assigned property (ID: " + userPropertyId + ")");
            }
            return;
        }
        throw new ForbiddenException("Only ADMIN or assigned PROPERTY_MANAGER can modify seasonal pricing");
    }

    public SeasonalPricingResponse mapToResponse(SeasonalPricing rule) {
        return new SeasonalPricingResponse(
                rule.getId(),
                rule.getPropertyId(),
                rule.getName(),
                rule.getStartDate(),
                rule.getEndDate(),
                rule.getMultiplier()
        );
    }
}
