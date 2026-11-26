package com.starlightstays.room.dto;

import jakarta.validation.constraints.NotBlank;

public class PropertyRequest {

    @NotBlank(message = "Property name is required")
    private String name;

    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "Address is required")
    private String address;

    private String description;
    private boolean active = true;

    public PropertyRequest() {}

    public PropertyRequest(String name, String city, String address, String description, boolean active) {
        this.name = name;
        this.city = city;
        this.address = address;
        this.description = description;
        this.active = active;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
