package com.starlightstays.room.dto;

import com.starlightstays.room.entity.RoomStatus;
import com.starlightstays.room.entity.RoomType;
import java.math.BigDecimal;

public class RoomResponse {
    private Long id;
    private Long propertyId;
    private String roomNumber;
    private RoomType type;
    private int capacity;
    private BigDecimal basePricePerNight;
    private String amenities;
    private RoomStatus status;
    private Long version;

    public RoomResponse() {}

    public RoomResponse(Long id, Long propertyId, String roomNumber, RoomType type, int capacity, BigDecimal basePricePerNight, String amenities, RoomStatus status, Long version) {
        this.id = id;
        this.propertyId = propertyId;
        this.roomNumber = roomNumber;
        this.type = type;
        this.capacity = capacity;
        this.basePricePerNight = basePricePerNight;
        this.amenities = amenities;
        this.status = status;
        this.version = version;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public RoomType getType() { return type; }
    public void setType(RoomType type) { this.type = type; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public BigDecimal getBasePricePerNight() { return basePricePerNight; }
    public void setBasePricePerNight(BigDecimal basePricePerNight) { this.basePricePerNight = basePricePerNight; }
    public String getAmenities() { return amenities; }
    public void setAmenities(String amenities) { this.amenities = amenities; }
    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
