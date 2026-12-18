package com.household.auth;
import jakarta.validation.constraints.*;
public class AuthDtos {
 public record RegisterRequest(@NotBlank @Size(max=120) String fullName,
  @NotBlank @Email @Pattern(regexp="(?i)^[A-Z0-9._%+-]+@gmail\\.com$",message="Only @gmail.com addresses are allowed") String email,
  @NotBlank @Size(min=8,max=72) String password) {}
 public record VerifyRequest(@NotBlank @Email String email,@NotBlank @Pattern(regexp="\\d{6}") String otp) {}
 public record LoginRequest(@NotBlank @Email String email,@NotBlank String password) {}
 public record MessageResponse(String message) {}
 public record TokenResponse(String token,String tokenType,long userId,String fullName,String email) {}
}
