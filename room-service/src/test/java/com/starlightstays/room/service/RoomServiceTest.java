package com.starlightstays.room.service;

import com.starlightstays.room.dto.RoomRequest;
import com.starlightstays.room.dto.RoomResponse;
import com.starlightstays.room.entity.Room;
import com.starlightstays.room.entity.RoomStatus;
import com.starlightstays.room.entity.RoomType;
import com.starlightstays.room.exception.BadRequestException;
import com.starlightstays.room.exception.ForbiddenException;
import com.starlightstays.room.exception.ResourceNotFoundException;
import com.starlightstays.room.repository.PropertyRepository;
import com.starlightstays.room.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private PricingCalculator pricingCalculator;

    @InjectMocks
    private RoomService roomService;

    private Room sampleRoom;

    @BeforeEach
    void setUp() {
        sampleRoom = new Room(1L, 10L, "101", RoomType.STANDARD, 2, new BigDecimal("2500.00"), "AC", RoomStatus.ACTIVE);
    }

    @Test
    @DisplayName("Admin can create room for any property")
    void testAdminCreateRoom() {
        RoomRequest request = new RoomRequest();
        request.setPropertyId(10L);
        request.setRoomNumber("101");
        request.setType(RoomType.STANDARD);
        request.setCapacity(2);
        request.setBasePricePerNight(new BigDecimal("2500.00"));
        request.setStatus(RoomStatus.ACTIVE);

        when(propertyRepository.existsById(10L)).thenReturn(true);
        when(roomRepository.existsByPropertyIdAndRoomNumber(10L, "101")).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenReturn(sampleRoom);

        RoomResponse response = roomService.createRoom(request, "ADMIN", null);
        assertNotNull(response);
        assertEquals("101", response.getRoomNumber());
        assertEquals(10L, response.getPropertyId());
    }

    @Test
    @DisplayName("Property manager can create room for assigned property")
    void testManagerCreateRoomAssignedProperty() {
        RoomRequest request = new RoomRequest();
        request.setPropertyId(10L);
        request.setRoomNumber("101");
        request.setType(RoomType.STANDARD);
        request.setCapacity(2);
        request.setBasePricePerNight(new BigDecimal("2500.00"));
        request.setStatus(RoomStatus.ACTIVE);

        when(propertyRepository.existsById(10L)).thenReturn(true);
        when(roomRepository.existsByPropertyIdAndRoomNumber(10L, "101")).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenReturn(sampleRoom);

        RoomResponse response = roomService.createRoom(request, "PROPERTY_MANAGER", 10L);
        assertNotNull(response);
        assertEquals(10L, response.getPropertyId());
    }

    @Test
    @DisplayName("Property manager cannot create room for different property")
    void testManagerCreateRoomDifferentPropertyThrowsForbidden() {
        RoomRequest request = new RoomRequest();
        request.setPropertyId(20L); // Assigned to 10, attempts 20

        assertThrows(ForbiddenException.class, () -> roomService.createRoom(request, "PROPERTY_MANAGER", 10L));
        verify(roomRepository, never()).save(any());
    }

    @Test
    @DisplayName("Duplicate room number in same property throws BadRequestException")
    void testDuplicateRoomNumber() {
        RoomRequest request = new RoomRequest();
        request.setPropertyId(10L);
        request.setRoomNumber("101");

        when(propertyRepository.existsById(10L)).thenReturn(true);
        when(roomRepository.existsByPropertyIdAndRoomNumber(10L, "101")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> roomService.createRoom(request, "ADMIN", null));
    }

    @Test
    @DisplayName("Delete room sets status to INACTIVE")
    void testDeleteRoomDeactivates() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(sampleRoom));

        roomService.deleteRoom(1L, "ADMIN", null);
        assertEquals(RoomStatus.INACTIVE, sampleRoom.getStatus());
        verify(roomRepository).save(sampleRoom);
    }
}
