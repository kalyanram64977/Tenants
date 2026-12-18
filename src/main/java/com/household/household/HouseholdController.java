package com.household.household;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/households")
public class HouseholdController {

    private final HouseholdService householdService;

    public HouseholdController(HouseholdService householdService) {
        this.householdService = householdService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HouseholdDtos.HouseholdResponse createHousehold(
            @Valid @RequestBody HouseholdDtos.CreateHouseholdRequest request,
            Authentication authentication
    ) {
        return householdService.createHousehold(authentication.getName(), request);
    }

    @GetMapping
    public List<HouseholdDtos.HouseholdResponse> listMyHouseholds(Authentication authentication) {
        return householdService.listMyHouseholds(authentication.getName());
    }

    @PostMapping("/join")
    public HouseholdDtos.JoinHouseholdResponse joinByInviteCode(
            @Valid @RequestBody HouseholdDtos.JoinHouseholdRequest request,
            Authentication authentication
    ) {
        return householdService.joinByInviteCode(authentication.getName(), request);
    }

    @GetMapping("/invitations")
    public List<HouseholdDtos.InvitationResponse> listMyInvitations(Authentication authentication) {
        return householdService.listMyInvitations(authentication.getName());
    }

    @GetMapping("/{householdId}")
    public HouseholdDtos.HouseholdResponse getHousehold(
            @PathVariable Long householdId,
            Authentication authentication
    ) {
        return householdService.getHousehold(authentication.getName(), householdId);
    }

    @PostMapping("/{householdId}/invite")
    @ResponseStatus(HttpStatus.CREATED)
    public HouseholdDtos.MemberResponse inviteMember(
            @PathVariable Long householdId,
            @Valid @RequestBody HouseholdDtos.InviteMemberRequest request,
            Authentication authentication
    ) {
        return householdService.inviteMember(authentication.getName(), householdId, request);
    }

    @PostMapping("/{householdId}/accept")
    public HouseholdDtos.JoinHouseholdResponse acceptInvitation(
            @PathVariable Long householdId,
            Authentication authentication
    ) {
        return householdService.acceptInvitation(authentication.getName(), householdId);
    }

    @PostMapping("/{householdId}/decline")
    public HouseholdDtos.MessageResponse declineInvitation(
            @PathVariable Long householdId,
            Authentication authentication
    ) {
        return householdService.declineInvitation(authentication.getName(), householdId);
    }

    @PostMapping("/{householdId}/leave")
    public HouseholdDtos.MessageResponse leaveHousehold(
            @PathVariable Long householdId,
            Authentication authentication
    ) {
        return householdService.leaveHousehold(authentication.getName(), householdId);
    }

    @GetMapping("/{householdId}/members")
    public List<HouseholdDtos.MemberResponse> listMembers(
            @PathVariable Long householdId,
            Authentication authentication
    ) {
        return householdService.listMembers(authentication.getName(), householdId);
    }

    @PatchMapping("/{householdId}/members/{memberId}/role")
    public HouseholdDtos.MemberResponse updateMemberRole(
            @PathVariable Long householdId,
            @PathVariable Long memberId,
            @Valid @RequestBody HouseholdDtos.UpdateMemberRoleRequest request,
            Authentication authentication
    ) {
        return householdService.updateMemberRole(authentication.getName(), householdId, memberId, request);
    }

    @DeleteMapping("/{householdId}/members/{memberId}")
    public HouseholdDtos.MessageResponse removeMember(
            @PathVariable Long householdId,
            @PathVariable Long memberId,
            Authentication authentication
    ) {
        return householdService.removeMember(authentication.getName(), householdId, memberId);
    }
}
