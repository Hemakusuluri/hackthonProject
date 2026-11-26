package com.starlightstays.room.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PriceCalculationResponse {
    private Long roomId;
    private Long propertyId;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private long numberOfNights;
    private BigDecimal basePricePerNight;
    private BigDecimal totalAmount;
    private List<NightlyPrice> nightlyBreakdown;

    public static class NightlyPrice {
        private LocalDate date;
        private BigDecimal basePrice;
        private BigDecimal multiplier;
        private BigDecimal price;
        private String appliedSeason;

        public NightlyPrice() {}

        public NightlyPrice(LocalDate date, BigDecimal basePrice, BigDecimal multiplier, BigDecimal price, String appliedSeason) {
            this.date = date;
            this.basePrice = basePrice;
            this.multiplier = multiplier;
            this.price = price;
            this.appliedSeason = appliedSeason;
        }

        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        public BigDecimal getBasePrice() { return basePrice; }
        public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
        public BigDecimal getMultiplier() { return multiplier; }
        public void setMultiplier(BigDecimal multiplier) { this.multiplier = multiplier; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public String getAppliedSeason() { return appliedSeason; }
        public void setAppliedSeason(String appliedSeason) { this.appliedSeason = appliedSeason; }
    }

    public PriceCalculationResponse() {}

    public PriceCalculationResponse(Long roomId, Long propertyId, LocalDate checkInDate, LocalDate checkOutDate, long numberOfNights, BigDecimal basePricePerNight, BigDecimal totalAmount, List<NightlyPrice> nightlyBreakdown) {
        this.roomId = roomId;
        this.propertyId = propertyId;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.numberOfNights = numberOfNights;
        this.basePricePerNight = basePricePerNight;
        this.totalAmount = totalAmount;
        this.nightlyBreakdown = nightlyBreakdown;
    }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate checkInDate) { this.checkInDate = checkInDate; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate checkOutDate) { this.checkOutDate = checkOutDate; }
    public long getNumberOfNights() { return numberOfNights; }
    public void setNumberOfNights(long numberOfNights) { this.numberOfNights = numberOfNights; }
    public BigDecimal getBasePricePerNight() { return basePricePerNight; }
    public void setBasePricePerNight(BigDecimal basePricePerNight) { this.basePricePerNight = basePricePerNight; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public List<NightlyPrice> getNightlyBreakdown() { return nightlyBreakdown; }
    public void setNightlyBreakdown(List<NightlyPrice> nightlyBreakdown) { this.nightlyBreakdown = nightlyBreakdown; }
}
