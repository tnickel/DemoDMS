package com.demodms.dto;

import java.util.Map;

public record TokenResponse(String token, String type, Map<String, Object> user) {
    public TokenResponse(String token, Map<String, Object> user) {
        this(token, "Bearer", user);
    }
}
