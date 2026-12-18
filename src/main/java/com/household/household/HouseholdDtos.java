package com.household.household;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class HouseholdDtos {

    public record CreateHouseholdRequest(
            @NotBlank(message = "Household name is required")
            @Size(max = 120, message = "Household name must be at most 120 characters")
            String name,

            @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter code")
            String currency
    ) {
    }

    public record JoinHouseholdRequest(
            @NotBlank(message = "Invite code is required")
            @Size(max = 32, message = "Invite code must be at most 32 characters")
            String inviteCode
    ) {
    }

    public record InviteMemberRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Valid email is required")
            String email,

            String role
    ) {
    }

    public record UpdateMemberRoleRequest(
            @NotBlank(message = "Role is required")
            String role
    ) {
    }

    public record HouseholdResponse(
            Long id,
            String name,
            String currency,
            String inviteCode,
            String status,
            Long ownerMemberId,
            String role,
            String memberStatus,
            Long walletId,
            Instant createdAt
    ) {
    }

    public record JoinHouseholdResponse(
            Long householdId,
            String name,
            String currency,
            String status,
            Long memberId,
            String role,
            String memberStatus,
            Long walletId,
            Instant joinedAt
    ) {
    }

    public record InvitationResponse(
            Long householdId,
            String householdName,
            String currency,
            Long memberId,
            String role,
            String status
    ) {
    }

    public record MemberResponse(
            Long memberId,
            Long userId,
            String fullName,
            String email,
            String role,
            String status,
            Instant joinedAt
    ) {
    }

    public record MessageResponse(String message) {
    }
}
