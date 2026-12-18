package com.household.auth;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AuthenticatedController {
    @GetMapping("/api/me")
    public Map<String, String> currentUser(Authentication authentication) {
        return Map.of("email", authentication.getName(), "message", "JWT authentication successful");
    }
}
