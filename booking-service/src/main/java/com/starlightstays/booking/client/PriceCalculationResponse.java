package com.starlightstays.booking.client;

import java.math.BigDecimal;
import java.util.List;

public class PriceCalculationResponse {
    private Long roomId;
    private String checkIn;
    private String checkOut;
    private int totalNights;
    private BigDecimal totalPrice;
    private List<NightlyPrice> nightlyPrices;

    public PriceCalculationResponse() {}

    public static class NightlyPrice {
        private String date;
        private BigDecimal price;
        private BigDecimal multiplier;

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public BigDecimal getMultiplier() { return multiplier; }
        public void setMultiplier(BigDecimal multiplier) { this.multiplier = multiplier; }
    }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public String getCheckIn() { return checkIn; }
    public void setCheckIn(String checkIn) { this.checkIn = checkIn; }
    public String getCheckOut() { return checkOut; }
    public void setCheckOut(String checkOut) { this.checkOut = checkOut; }
    public int getTotalNights() { return totalNights; }
    public void setTotalNights(int totalNights) { this.totalNights = totalNights; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public List<NightlyPrice> getNightlyPrices() { return nightlyPrices; }
    public void setNightlyPrices(List<NightlyPrice> nightlyPrices) { this.nightlyPrices = nightlyPrices; }
}
