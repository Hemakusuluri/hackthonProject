package com.starlightstays.booking.client;

import com.starlightstays.booking.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RoomServiceClientFallback implements RoomServiceClient {

    private static final Logger log = LoggerFactory.getLogger(RoomServiceClientFallback.class);

    @Override
    public RoomResponse getRoomById(Long id) {
        log.error("Room-service is unavailable: getRoomById fallback triggered for roomId={}", id);
        throw new ServiceUnavailableException("Room service is currently unavailable. Please try again later.");
    }

    @Override
    public List<RoomResponse> getActiveRoomsByProperty(Long propertyId) {
        log.error("Room-service is unavailable: getActiveRoomsByProperty fallback triggered for propertyId={}", propertyId);
        throw new ServiceUnavailableException("Room service is currently unavailable. Please try again later.");
    }

    @Override
    public PriceCalculationResponse getRoomPrice(Long id, String checkIn, String checkOut) {
        log.error("Room-service is unavailable: getRoomPrice fallback triggered for roomId={}", id);
        throw new ServiceUnavailableException("Room service is currently unavailable. Please try again later.");
    }
}
