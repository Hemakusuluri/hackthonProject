package com.starlightstays.user.dto;

import jakarta.validation.constraints.NotNull;

public class UpdateEnabledRequest {

    @NotNull(message = "Enabled flag is required")
    private Boolean enabled;

    public UpdateEnabledRequest() {}

    public UpdateEnabledRequest(Boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
}
