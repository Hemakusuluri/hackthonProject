package com.starlightstays.room.service;

import com.starlightstays.room.dto.*;
import com.starlightstays.room.entity.Room;
import com.starlightstays.room.entity.RoomStatus;
import com.starlightstays.room.entity.RoomType;
import com.starlightstays.room.exception.BadRequestException;
import com.starlightstays.room.exception.ForbiddenException;
import com.starlightstays.room.exception.ResourceNotFoundException;
import com.starlightstays.room.repository.PropertyRepository;
import com.starlightstays.room.repository.RoomRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final PropertyRepository propertyRepository;
    private final PricingCalculator pricingCalculator;

    public RoomService(RoomRepository roomRepository,
                       PropertyRepository propertyRepository,
                       PricingCalculator pricingCalculator) {
        this.roomRepository = roomRepository;
        this.propertyRepository = propertyRepository;
        this.pricingCalculator = pricingCalculator;
    }

    public Page<RoomResponse> getRooms(Long propertyId,
                                       RoomType type,
                                       Integer minCapacity,
                                       BigDecimal maxPrice,
                                       RoomStatus status,
                                       Pageable pageable) {

        Specification<Room> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (propertyId != null) {
                predicates.add(cb.equal(root.get("propertyId"), propertyId));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (minCapacity != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("capacity"), minCapacity));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("basePricePerNight"), maxPrice));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return roomRepository.findAll(spec, pageable).map(this::mapToResponse);
    }

    public List<RoomResponse> getActiveRoomsForProperty(Long propertyId) {
        return roomRepository.findByPropertyIdAndStatus(propertyId, RoomStatus.ACTIVE).stream()
                .map(this::mapToResponse)
                .toList();
    }

    public RoomResponse getRoomById(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
        return mapToResponse(room);
    }

    public Room getRoomEntity(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    public PriceCalculationResponse calculatePrice(Long roomId, LocalDate checkInDate, LocalDate checkOutDate) {
        Room room = getRoomEntity(roomId);
        return pricingCalculator.calculatePrice(room, checkInDate, checkOutDate);
    }

    @Transactional
    public RoomResponse createRoom(RoomRequest request, String userRole, Long userPropertyId) {
        validateManagerAccess(request.getPropertyId(), userRole, userPropertyId);

        if (!propertyRepository.existsById(request.getPropertyId())) {
            throw new ResourceNotFoundException("Property not found with id: " + request.getPropertyId());
        }

        if (roomRepository.existsByPropertyIdAndRoomNumber(request.getPropertyId(), request.getRoomNumber())) {
            throw new BadRequestException("Room number " + request.getRoomNumber() + " already exists in property " + request.getPropertyId());
        }

        Room room = new Room(
                null,
                request.getPropertyId(),
                request.getRoomNumber().trim(),
                request.getType(),
                request.getCapacity(),
                request.getBasePricePerNight(),
                request.getAmenities(),
                request.getStatus()
        );

        Room saved = roomRepository.save(room);
        return mapToResponse(saved);
    }

    @Transactional
    public RoomResponse updateRoom(Long id, RoomRequest request, String userRole, Long userPropertyId) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        validateManagerAccess(room.getPropertyId(), userRole, userPropertyId);
        validateManagerAccess(request.getPropertyId(), userRole, userPropertyId);

        room.setPropertyId(request.getPropertyId());
        room.setRoomNumber(request.getRoomNumber().trim());
        room.setType(request.getType());
        room.setCapacity(request.getCapacity());
        room.setBasePricePerNight(request.getBasePricePerNight());
        room.setAmenities(request.getAmenities());
        room.setStatus(request.getStatus());

        Room updated = roomRepository.save(room);
        return mapToResponse(updated);
    }

    @Transactional
    public void deleteRoom(Long id, String userRole, Long userPropertyId) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        validateManagerAccess(room.getPropertyId(), userRole, userPropertyId);

        room.setStatus(RoomStatus.INACTIVE);
        roomRepository.save(room);
    }

    private void validateManagerAccess(Long propertyId, String userRole, Long userPropertyId) {
        if ("ADMIN".equals(userRole)) {
            return;
        }
        if ("PROPERTY_MANAGER".equals(userRole)) {
            if (userPropertyId == null || !userPropertyId.equals(propertyId)) {
                throw new ForbiddenException("Property managers can only manage rooms for their assigned property (ID: " + userPropertyId + ")");
            }
            return;
        }
        throw new ForbiddenException("Only ADMIN or assigned PROPERTY_MANAGER can modify rooms");
    }

    public RoomResponse mapToResponse(Room room) {
        return new RoomResponse(
                room.getId(),
                room.getPropertyId(),
                room.getRoomNumber(),
                room.getType(),
                room.getCapacity(),
                room.getBasePricePerNight(),
                room.getAmenities(),
                room.getStatus(),
                room.getVersion()
        );
    }
}
