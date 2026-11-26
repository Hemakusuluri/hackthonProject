package com.starlightstays.room.controller;

import com.starlightstays.room.dto.*;
import com.starlightstays.room.entity.RoomStatus;
import com.starlightstays.room.entity.RoomType;
import com.starlightstays.room.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.InetAddress;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rooms")
@Tag(name = "Rooms", description = "Room Management & Dynamic Pricing Endpoints")
public class RoomController {

    private final RoomService roomService;

    @Value("${server.port:8082}")
    private int serverPort;

    @Value("${spring.application.name:room-service}")
    private String applicationName;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    private String getUserRole(HttpServletRequest request) {
        Object role = request.getAttribute("USER_ROLE");
        return role != null ? role.toString() : "";
    }

    private Long getUserPropertyId(HttpServletRequest request) {
        Object prop = request.getAttribute("USER_PROPERTY_ID");
        return prop != null ? Long.parseLong(prop.toString()) : null;
    }

    @GetMapping("/instance-info")
    @Operation(summary = "Load balancing diagnostic: returns current service instance host and port")
    public ResponseEntity<InstanceInfoResponse> getInstanceInfo() {
        String host;
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            host = "localhost";
        }
        return ResponseEntity.ok(new InstanceInfoResponse(
                host + ":" + serverPort,
                host,
                serverPort,
                applicationName
        ));
    }

    @GetMapping
    @Operation(summary = "Search rooms with filtering, pagination, and sorting")
    public ResponseEntity<Page<RoomResponse>> getRooms(
            @RequestParam(required = false) Long propertyId,
            @RequestParam(required = false) RoomType type,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) RoomStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,asc") String[] sort) {

        Sort.Direction direction = sort.length > 1 && sort[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sort[0]));

        return ResponseEntity.ok(roomService.getRooms(propertyId, type, minCapacity, maxPrice, status, pageable));
    }

    @GetMapping("/property/{propertyId}/active")
    @Operation(summary = "Internal Feign API: Get all active rooms for a property")
    public ResponseEntity<List<RoomResponse>> getActiveRoomsForProperty(@PathVariable Long propertyId) {
        return ResponseEntity.ok(roomService.getActiveRoomsForProperty(propertyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get room details by ID")
    public ResponseEntity<RoomResponse> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }

    @GetMapping("/{id}/price")
    @Operation(summary = "Calculate dynamic price for stay applying seasonal multipliers")
    public ResponseEntity<PriceCalculationResponse> calculatePrice(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {

        return ResponseEntity.ok(roomService.calculatePrice(id, checkIn, checkOut));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROPERTY_MANAGER')")
    @Operation(summary = "Create a room (ADMIN or assigned PROPERTY_MANAGER)")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest request,
                                                   HttpServletRequest httpRequest) {
        String role = getUserRole(httpRequest);
        Long propId = getUserPropertyId(httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(request, role, propId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROPERTY_MANAGER')")
    @Operation(summary = "Update room details (ADMIN or assigned PROPERTY_MANAGER)")
    public ResponseEntity<RoomResponse> updateRoom(@PathVariable Long id,
                                                   @Valid @RequestBody RoomRequest request,
                                                   HttpServletRequest httpRequest) {
        String role = getUserRole(httpRequest);
        Long propId = getUserPropertyId(httpRequest);
        return ResponseEntity.ok(roomService.updateRoom(id, request, role, propId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROPERTY_MANAGER')")
    @Operation(summary = "Deactivate a room (ADMIN or assigned PROPERTY_MANAGER)")
    public ResponseEntity<Map<String, String>> deleteRoom(@PathVariable Long id,
                                                          HttpServletRequest httpRequest) {
        String role = getUserRole(httpRequest);
        Long propId = getUserPropertyId(httpRequest);
        roomService.deleteRoom(id, role, propId);
        return ResponseEntity.ok(Map.of("message", "Room deactivated successfully"));
    }
}
