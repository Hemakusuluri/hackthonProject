package com.starlightstays.booking.dto;

import java.math.BigDecimal;

public class CancellationResponse {
    private Long bookingId;
    private String bookingReference;
    private String status;
    private BigDecimal totalAmount;
    private BigDecimal cancellationCharge;
    private BigDecimal refundAmount;
    private String message;

    public CancellationResponse() {}

    // Getters and setters
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getBookingReference() { return bookingReference; }
    public void setBookingReference(String bookingReference) { this.bookingReference = bookingReference; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public BigDecimal getCancellationCharge() { return cancellationCharge; }
    public void setCancellationCharge(BigDecimal cancellationCharge) { this.cancellationCharge = cancellationCharge; }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
