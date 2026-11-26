package com.starlightstays.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ROOM-SERVICE", fallback = RoomServiceClientFallback.class, configuration = FeignClientConfig.class)
public interface RoomServiceClient {

    @GetMapping("/rooms/{id}")
    RoomResponse getRoomById(@PathVariable("id") Long id);

    @GetMapping("/rooms/property/{propertyId}/active")
    List<RoomResponse> getActiveRoomsByProperty(@PathVariable("propertyId") Long propertyId);

    @GetMapping("/rooms/{id}/price")
    PriceCalculationResponse getRoomPrice(@PathVariable("id") Long id,
                                          @RequestParam("checkIn") String checkIn,
                                          @RequestParam("checkOut") String checkOut);
}
