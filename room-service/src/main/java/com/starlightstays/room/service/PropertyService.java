package com.starlightstays.room.service;

import com.starlightstays.room.dto.PropertyRequest;
import com.starlightstays.room.dto.PropertyResponse;
import com.starlightstays.room.entity.Property;
import com.starlightstays.room.exception.ResourceNotFoundException;
import com.starlightstays.room.repository.PropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    public List<PropertyResponse> getAllActiveProperties() {
        return propertyRepository.findByActiveTrue().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<PropertyResponse> getAllProperties() {
        return propertyRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public PropertyResponse getPropertyById(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + id));
        return mapToResponse(property);
    }

    @Transactional
    public PropertyResponse createProperty(PropertyRequest request) {
        Property property = new Property(
                null,
                request.getName().trim(),
                request.getCity().trim(),
                request.getAddress().trim(),
                request.getDescription(),
                request.isActive()
        );
        Property saved = propertyRepository.save(property);
        return mapToResponse(saved);
    }

    @Transactional
    public PropertyResponse updateProperty(Long id, PropertyRequest request) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + id));

        property.setName(request.getName().trim());
        property.setCity(request.getCity().trim());
        property.setAddress(request.getAddress().trim());
        property.setDescription(request.getDescription());
        property.setActive(request.isActive());

        Property saved = propertyRepository.save(property);
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteProperty(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found with id: " + id));
        property.setActive(false);
        propertyRepository.save(property);
    }

    public PropertyResponse mapToResponse(Property property) {
        return new PropertyResponse(
                property.getId(),
                property.getName(),
                property.getCity(),
                property.getAddress(),
                property.getDescription(),
                property.isActive()
        );
    }
}
