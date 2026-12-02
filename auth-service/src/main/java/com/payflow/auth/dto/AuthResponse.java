package com.payflow.auth.dto;

public record AuthResponse(
        String userId,
        String fullName,
        String email,
        String role,
        String accessToken,
        String tokenType
) {}