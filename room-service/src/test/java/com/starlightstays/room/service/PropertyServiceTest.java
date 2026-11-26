package com.starlightstays.room.service;

import com.starlightstays.room.dto.PropertyRequest;
import com.starlightstays.room.dto.PropertyResponse;
import com.starlightstays.room.entity.Property;
import com.starlightstays.room.exception.ResourceNotFoundException;
import com.starlightstays.room.repository.PropertyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PropertyServiceTest {

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private PropertyService propertyService;

    private Property sampleProperty;

    @BeforeEach
    void setUp() {
        sampleProperty = new Property(1L, "Starlight Mumbai", "Mumbai", "Marine Drive", "Seaside resort", true);
    }

    @Test
    @DisplayName("Get all active properties returns active list")
    void testGetActiveProperties() {
        when(propertyRepository.findByActiveTrue()).thenReturn(List.of(sampleProperty));

        List<PropertyResponse> result = propertyService.getAllActiveProperties();
        assertEquals(1, result.size());
        assertEquals("Starlight Mumbai", result.get(0).getName());
        assertTrue(result.get(0).isActive());
    }

    @Test
    @DisplayName("Create property saves and returns property response")
    void testCreateProperty() {
        PropertyRequest request = new PropertyRequest("Starlight Goa", "Goa", "Calangute Beach", "Beach resort", true);
        Property savedProp = new Property(2L, "Starlight Goa", "Goa", "Calangute Beach", "Beach resort", true);

        when(propertyRepository.save(any(Property.class))).thenReturn(savedProp);

        PropertyResponse response = propertyService.createProperty(request);
        assertNotNull(response);
        assertEquals(2L, response.getId());
        assertEquals("Starlight Goa", response.getName());
    }

    @Test
    @DisplayName("Delete property marks property inactive")
    void testDeleteProperty() {
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(sampleProperty));

        propertyService.deleteProperty(1L);
        assertFalse(sampleProperty.isActive());
        verify(propertyRepository).save(sampleProperty);
    }

    @Test
    @DisplayName("Non-existent property ID throws ResourceNotFoundException")
    void testPropertyNotFound() {
        when(propertyRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> propertyService.getPropertyById(99L));
    }
}
