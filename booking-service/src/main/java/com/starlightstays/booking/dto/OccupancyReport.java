package com.starlightstays.booking.dto;

import java.math.BigDecimal;

public class OccupancyReport {
    private Long propertyId;
    private String fromDate;
    private String toDate;
    private long totalRoomNights;
    private long occupiedNights;
    private double occupancyRate;
    private long totalBookings;

    public OccupancyReport() {}

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
    public String getFromDate() { return fromDate; }
    public void setFromDate(String fromDate) { this.fromDate = fromDate; }
    public String getToDate() { return toDate; }
    public void setToDate(String toDate) { this.toDate = toDate; }
    public long getTotalRoomNights() { return totalRoomNights; }
    public void setTotalRoomNights(long totalRoomNights) { this.totalRoomNights = totalRoomNights; }
    public long getOccupiedNights() { return occupiedNights; }
    public void setOccupiedNights(long occupiedNights) { this.occupiedNights = occupiedNights; }
    public double getOccupancyRate() { return occupancyRate; }
    public void setOccupancyRate(double occupancyRate) { this.occupancyRate = occupancyRate; }
    public long getTotalBookings() { return totalBookings; }
    public void setTotalBookings(long totalBookings) { this.totalBookings = totalBookings; }
}
