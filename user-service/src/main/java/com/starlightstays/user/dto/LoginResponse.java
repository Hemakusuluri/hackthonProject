package com.starlightstays.user.dto;

public class LoginResponse {
    private String tempToken;
    private String message;

    public LoginResponse() {}

    public LoginResponse(String tempToken, String message) {
        this.tempToken = tempToken;
        this.message = message;
    }

    public String getTempToken() { return tempToken; }
    public void setTempToken(String tempToken) { this.tempToken = tempToken; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
