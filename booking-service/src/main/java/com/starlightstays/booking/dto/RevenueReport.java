package com.starlightstays.booking.dto;

import java.math.BigDecimal;

public class RevenueReport {
    private String fromDate;
    private String toDate;
    private BigDecimal totalRevenue;
    private long totalBookings;
    private long cancelledBookings;
    private BigDecimal cancellationChargesCollected;
    private BigDecimal averageBookingValue;

    public RevenueReport() {}

    public String getFromDate() { return fromDate; }
    public void setFromDate(String fromDate) { this.fromDate = fromDate; }
    public String getToDate() { return toDate; }
    public void setToDate(String toDate) { this.toDate = toDate; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public long getTotalBookings() { return totalBookings; }
    public void setTotalBookings(long totalBookings) { this.totalBookings = totalBookings; }
    public long getCancelledBookings() { return cancelledBookings; }
    public void setCancelledBookings(long cancelledBookings) { this.cancelledBookings = cancelledBookings; }
    public BigDecimal getCancellationChargesCollected() { return cancellationChargesCollected; }
    public void setCancellationChargesCollected(BigDecimal cancellationChargesCollected) { this.cancellationChargesCollected = cancellationChargesCollected; }
    public BigDecimal getAverageBookingValue() { return averageBookingValue; }
    public void setAverageBookingValue(BigDecimal averageBookingValue) { this.averageBookingValue = averageBookingValue; }
}
