package com.starlightstays.room.dto;

public class PropertyResponse {
    private Long id;
    private String name;
    private String city;
    private String address;
    private String description;
    private boolean active;

    public PropertyResponse() {}

    public PropertyResponse(Long id, String name, String city, String address, String description, boolean active) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.address = address;
        this.description = description;
        this.active = active;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
