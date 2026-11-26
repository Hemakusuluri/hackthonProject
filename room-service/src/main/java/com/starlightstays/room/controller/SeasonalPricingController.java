package com.starlightstays.room.controller;

import com.starlightstays.room.dto.SeasonalPricingRequest;
import com.starlightstays.room.dto.SeasonalPricingResponse;
import com.starlightstays.room.service.SeasonalPricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/seasonal-pricing")
@Tag(name = "Seasonal Pricing", description = "Endpoints for Peak Vacation Season Multipliers")
public class SeasonalPricingController {

    private final SeasonalPricingService seasonalPricingService;

    public SeasonalPricingController(SeasonalPricingService seasonalPricingService) {
        this.seasonalPricingService = seasonalPricingService;
    }

    private String getUserRole(HttpServletRequest request) {
        Object role = request.getAttribute("USER_ROLE");
        return role != null ? role.toString() : "";
    }

    private Long getUserPropertyId(HttpServletRequest request) {
        Object prop = request.getAttribute("USER_PROPERTY_ID");
        return prop != null ? Long.parseLong(prop.toString()) : null;
    }

    @GetMapping
    @Operation(summary = "List seasonal pricing rules for a given property")
    public ResponseEntity<List<SeasonalPricingResponse>> getRulesForProperty(@RequestParam Long propertyId) {
        return ResponseEntity.ok(seasonalPricingService.getPricingRulesForProperty(propertyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get seasonal pricing rule by ID")
    public ResponseEntity<SeasonalPricingResponse> getRuleById(@PathVariable Long id) {
        return ResponseEntity.ok(seasonalPricingService.getPricingRuleById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROPERTY_MANAGER')")
    @Operation(summary = "Create seasonal pricing rule (ADMIN or assigned PROPERTY_MANAGER)")
    public ResponseEntity<SeasonalPricingResponse> createRule(@Valid @RequestBody SeasonalPricingRequest request,
                                                              HttpServletRequest httpRequest) {
        String role = getUserRole(httpRequest);
        Long propId = getUserPropertyId(httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(seasonalPricingService.createRule(request, role, propId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROPERTY_MANAGER')")
    @Operation(summary = "Update seasonal pricing rule (ADMIN or assigned PROPERTY_MANAGER)")
    public ResponseEntity<SeasonalPricingResponse> updateRule(@PathVariable Long id,
                                                              @Valid @RequestBody SeasonalPricingRequest request,
                                                              HttpServletRequest httpRequest) {
        String role = getUserRole(httpRequest);
        Long propId = getUserPropertyId(httpRequest);
        return ResponseEntity.ok(seasonalPricingService.updateRule(id, request, role, propId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROPERTY_MANAGER')")
    @Operation(summary = "Delete seasonal pricing rule (ADMIN or assigned PROPERTY_MANAGER)")
    public ResponseEntity<Map<String, String>> deleteRule(@PathVariable Long id,
                                                          HttpServletRequest httpRequest) {
        String role = getUserRole(httpRequest);
        Long propId = getUserPropertyId(httpRequest);
        seasonalPricingService.deleteRule(id, role, propId);
        return ResponseEntity.ok(Map.of("message", "Seasonal pricing rule deleted successfully"));
    }
}
