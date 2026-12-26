package com.payflow.auth.dto;

public record InternalUserLookupResponse (
    String userId,
    String fullName,
    String email,
    String role,
    String status
){}
