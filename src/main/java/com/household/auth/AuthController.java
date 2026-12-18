package com.household.auth;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final AuthService service;
 public AuthController(AuthService service){this.service=service;}
 @PostMapping("/register") @ResponseStatus(HttpStatus.ACCEPTED)
 public AuthDtos.MessageResponse register(@Valid @RequestBody AuthDtos.RegisterRequest request){service.register(request);return new AuthDtos.MessageResponse("OTP sent to your Gmail address. Verify it to activate your account.");}
 @PostMapping("/verify")
 public AuthDtos.MessageResponse verify(@Valid @RequestBody AuthDtos.VerifyRequest request){service.verify(request);return new AuthDtos.MessageResponse("Email verified. You can now log in.");}
 @PostMapping("/login")
 public AuthDtos.TokenResponse login(@Valid @RequestBody AuthDtos.LoginRequest request){return service.login(request);}
}
