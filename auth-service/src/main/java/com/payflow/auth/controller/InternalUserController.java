package com.payflow.auth.controller;

import com.payflow.auth.dto.InternalUserLookupResponse;
import com.payflow.auth.entity.User;
import com.payflow.auth.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserRepository userRepository;
    private final String internalServiceKey;

    public InternalUserController(
            UserRepository userRepository,
            @Value("${payflow.internal-service-key}") String internalServiceKey
    ) {
        this.userRepository = userRepository;
        this.internalServiceKey = internalServiceKey;
    }

    @GetMapping("/lookup")
    public InternalUserLookupResponse lookupUser(
            @RequestParam String email,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    ) {
        if (!MessageDigest.isEqual(
                internalServiceKey.getBytes(),
                serviceKey.getBytes()
        )) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid service key"
            );
        }

        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Recipient not found"
                        )
                );

        if (!"ACTIVE".equals(user.getStatus().name())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recipient account is not active"
            );
        }

        return new InternalUserLookupResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name()
        );
    }
}