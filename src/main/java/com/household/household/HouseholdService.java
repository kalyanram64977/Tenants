package com.household.household;

import com.household.auth.User;
import com.household.auth.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class HouseholdService {

    private static final String INVITE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int INVITE_CODE_LENGTH = 10;

    private final HouseholdRepository households;
    private final HouseholdMemberRepository members;
    private final WalletRepository wallets;
    private final UserRepository users;
    private final SecureRandom random = new SecureRandom();

    public HouseholdService(
            HouseholdRepository households,
            HouseholdMemberRepository members,
            WalletRepository wallets,
            UserRepository users
    ) {
        this.households = households;
        this.members = members;
        this.wallets = wallets;
        this.users = users;
    }

    @Transactional
    public HouseholdDtos.HouseholdResponse createHousehold(
            String userEmail,
            HouseholdDtos.CreateHouseholdRequest request
    ) {
        User user = users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));

        String name = request.name().trim();
        String currency = (request.currency() == null || request.currency().isBlank())
                ? "INR"
                : request.currency().trim().toUpperCase(Locale.ROOT);
        Instant now = Instant.now();

        Household household = households.save(
                new Household(name, currency, user, generateUniqueInviteCode(), now)
        );

        HouseholdMember ownerMember = members.save(
                new HouseholdMember(
                        household,
                        user,
                        HouseholdMember.Role.OWNER,
                        HouseholdMember.Status.ACTIVE,
                        now
                )
        );

        Wallet wallet = wallets.save(new Wallet(household, now));

        return toResponse(household, ownerMember, wallet.getId());
    }

    @Transactional(readOnly = true)
    public List<HouseholdDtos.HouseholdResponse> listMyHouseholds(String userEmail) {
        User user = users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));

        List<HouseholdMember> memberships = members.findAllByUserIdAndStatusWithHousehold(
                user.getId(),
                HouseholdMember.Status.ACTIVE
        );
        if (memberships.isEmpty()) {
            return List.of();
        }

        List<Long> householdIds = memberships.stream()
                .map(m -> m.getHousehold().getId())
                .toList();
        Map<Long, Long> walletIdByHouseholdId = wallets.findByHouseholdIdIn(householdIds).stream()
                .collect(Collectors.toMap(w -> w.getHousehold().getId(), Wallet::getId));

        return memberships.stream()
                .map(m -> {
                    Household household = m.getHousehold();
                    return toResponse(household, m, walletIdByHouseholdId.get(household.getId()));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public HouseholdDtos.HouseholdResponse getHousehold(String userEmail, Long householdId) {
        User user = requireUser(userEmail);
        HouseholdMember membership = requireActiveMembership(householdId, user.getId());

        Household household = membership.getHousehold();
        Long walletId = wallets.findByHouseholdId(household.getId())
                .map(Wallet::getId)
                .orElse(null);

        return toResponse(household, membership, walletId);
    }

    @Transactional
    public HouseholdDtos.JoinHouseholdResponse joinByInviteCode(
            String userEmail,
            HouseholdDtos.JoinHouseholdRequest request
    ) {
        User user = requireUser(userEmail);
        String inviteCode = request.inviteCode().trim().toUpperCase(Locale.ROOT);
        Household household = households.findByInviteCode(inviteCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid invite code"));

        requireActiveHousehold(household);

        Instant now = Instant.now();
        HouseholdMember membership = members.findByHouseholdIdAndUserId(household.getId(), user.getId())
                .map(existing -> {
                    switch (existing.getStatus()) {
                        case ACTIVE -> throw new ResponseStatusException(
                                HttpStatus.CONFLICT, "You are already a member of this household"
                        );
                        case REMOVED -> throw new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "You were removed from this household and cannot rejoin with an invite code"
                        );
                        case INVITED -> existing.accept(now);
                        case LEFT -> existing.reactivate(HouseholdMember.Role.MEMBER, now);
                    }
                    return existing;
                })
                .orElseGet(() -> members.save(
                        new HouseholdMember(
                                household,
                                user,
                                HouseholdMember.Role.MEMBER,
                                HouseholdMember.Status.ACTIVE,
                                now
                        )
                ));

        Long walletId = wallets.findByHouseholdId(household.getId())
                .map(Wallet::getId)
                .orElse(null);

        return toJoinResponse(household, membership, walletId);
    }

    @Transactional
    public HouseholdDtos.MemberResponse inviteMember(
            String userEmail,
            Long householdId,
            HouseholdDtos.InviteMemberRequest request
    ) {
        User callerUser = requireUser(userEmail);
        HouseholdMember caller = requireActiveMembership(householdId, callerUser.getId());
        if (caller.getRole() == HouseholdMember.Role.MEMBER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only owners or admins can invite members");
        }

        Household household = caller.getHousehold();
        requireActiveHousehold(household);

        HouseholdMember.Role targetRole = parseAssignableRole(request.role(), true);
        if (targetRole == HouseholdMember.Role.ADMIN && caller.getRole() != HouseholdMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can invite an admin");
        }

        String targetEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User targetUser = users.findByEmailIgnoreCase(targetEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No registered user found with that email"
                ));
        if (!targetUser.isEmailVerified()) {
            throw new IllegalArgumentException("That user has not verified their email yet");
        }

        HouseholdMember membership = members.findByHouseholdIdAndUserId(household.getId(), targetUser.getId())
                .map(existing -> {
                    switch (existing.getStatus()) {
                        case ACTIVE -> throw new ResponseStatusException(
                                HttpStatus.CONFLICT, "User is already an active member"
                        );
                        case INVITED -> throw new ResponseStatusException(
                                HttpStatus.CONFLICT, "User already has a pending invitation"
                        );
                        case LEFT, REMOVED -> existing.invite(targetRole);
                    }
                    return existing;
                })
                .orElseGet(() -> members.save(
                        new HouseholdMember(
                                household,
                                targetUser,
                                targetRole,
                                HouseholdMember.Status.INVITED,
                                null
                        )
                ));

        return toMemberResponse(membership, targetUser);
    }

    @Transactional(readOnly = true)
    public List<HouseholdDtos.InvitationResponse> listMyInvitations(String userEmail) {
        User user = requireUser(userEmail);
        return members.findAllByUserIdAndStatusWithHousehold(user.getId(), HouseholdMember.Status.INVITED)
                .stream()
                .map(m -> {
                    Household h = m.getHousehold();
                    return new HouseholdDtos.InvitationResponse(
                            h.getId(),
                            h.getName(),
                            h.getCurrency(),
                            m.getId(),
                            m.getRole().name(),
                            m.getStatus().name()
                    );
                })
                .toList();
    }

    @Transactional
    public HouseholdDtos.JoinHouseholdResponse acceptInvitation(String userEmail, Long householdId) {
        User user = requireUser(userEmail);
        HouseholdMember invitation = members.findByHouseholdIdAndUserIdAndStatusWithHousehold(
                householdId,
                user.getId(),
                HouseholdMember.Status.INVITED
        ).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending invitation not found"));

        Household household = invitation.getHousehold();
        requireActiveHousehold(household);

        invitation.accept(Instant.now());
        Long walletId = wallets.findByHouseholdId(household.getId())
                .map(Wallet::getId)
                .orElse(null);

        return toJoinResponse(household, invitation, walletId);
    }

    @Transactional
    public HouseholdDtos.MessageResponse declineInvitation(String userEmail, Long householdId) {
        User user = requireUser(userEmail);
        HouseholdMember invitation = members.findByHouseholdIdAndUserIdAndStatusWithHousehold(
                householdId,
                user.getId(),
                HouseholdMember.Status.INVITED
        ).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending invitation not found"));

        members.delete(invitation);
        return new HouseholdDtos.MessageResponse("Invitation declined");
    }

    @Transactional(readOnly = true)
    public List<HouseholdDtos.MemberResponse> listMembers(String userEmail, Long householdId) {
        User user = requireUser(userEmail);
        requireActiveMembership(householdId, user.getId());

        return members.findAllByHouseholdIdWithUser(householdId).stream()
                .sorted(Comparator
                        .comparingInt((HouseholdMember m) -> switch (m.getRole()) {
                            case OWNER -> 0;
                            case ADMIN -> 1;
                            case MEMBER -> 2;
                        })
                        .thenComparing(HouseholdMember::getId))
                .map(m -> toMemberResponse(m, m.getUser()))
                .toList();
    }

    @Transactional
    public HouseholdDtos.MemberResponse updateMemberRole(
            String userEmail,
            Long householdId,
            Long memberId,
            HouseholdDtos.UpdateMemberRoleRequest request
    ) {
        User callerUser = requireUser(userEmail);
        HouseholdMember caller = requireActiveMembership(householdId, callerUser.getId());
        if (caller.getRole() != HouseholdMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can change member roles");
        }

        requireActiveHousehold(caller.getHousehold());

        HouseholdMember.Role targetRole = parseAssignableRole(request.role(), false);
        HouseholdMember target = members.findByIdAndHouseholdIdWithUser(memberId, householdId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));

        if (target.getStatus() != HouseholdMember.Status.ACTIVE) {
            throw new IllegalArgumentException("Only active members can have their role changed");
        }
        if (target.getRole() == HouseholdMember.Role.OWNER) {
            throw new IllegalArgumentException("Cannot change the owner's role");
        }

        target.updateRole(targetRole);
        return toMemberResponse(target, target.getUser());
    }

    @Transactional
    public HouseholdDtos.MessageResponse removeMember(String userEmail, Long householdId, Long memberId) {
        User callerUser = requireUser(userEmail);
        HouseholdMember caller = requireActiveMembership(householdId, callerUser.getId());
        if (caller.getRole() == HouseholdMember.Role.MEMBER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only owners or admins can remove members");
        }

        requireActiveHousehold(caller.getHousehold());

        HouseholdMember target = members.findByIdAndHouseholdIdWithUser(memberId, householdId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));

        if (target.getUser().getId().equals(callerUser.getId())) {
            throw new IllegalArgumentException("Use the leave endpoint to leave the household");
        }
        if (target.getRole() == HouseholdMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot remove the owner");
        }
        if (caller.getRole() == HouseholdMember.Role.ADMIN && target.getRole() != HouseholdMember.Role.MEMBER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admins can only remove members");
        }

        if (target.getStatus() == HouseholdMember.Status.INVITED) {
            members.delete(target);
            return new HouseholdDtos.MessageResponse("Invitation cancelled");
        }
        if (target.getStatus() != HouseholdMember.Status.ACTIVE) {
            throw new IllegalArgumentException("Member is not active");
        }

        target.markRemoved();
        return new HouseholdDtos.MessageResponse("Member removed");
    }

    @Transactional
    public HouseholdDtos.MessageResponse leaveHousehold(String userEmail, Long householdId) {
        User user = requireUser(userEmail);
        HouseholdMember membership = requireActiveMembership(householdId, user.getId());
        if (membership.getRole() == HouseholdMember.Role.OWNER) {
            throw new IllegalArgumentException("The owner cannot leave the household");
        }

        membership.markLeft();
        return new HouseholdDtos.MessageResponse("You have left the household");
    }

    private User requireUser(String userEmail) {
        return users.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
    }

    private HouseholdMember requireActiveMembership(Long householdId, Long userId) {
        return members.findByHouseholdIdAndUserIdAndStatusWithHousehold(
                householdId,
                userId,
                HouseholdMember.Status.ACTIVE
        ).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Household not found"));
    }

    private void requireActiveHousehold(Household household) {
        if (household.getStatus() != Household.Status.ACTIVE) {
            throw new IllegalArgumentException("This household is not active");
        }
    }

    private HouseholdMember.Role parseAssignableRole(String rawRole, boolean defaultToMember) {
        if (rawRole == null || rawRole.isBlank()) {
            if (defaultToMember) {
                return HouseholdMember.Role.MEMBER;
            }
            throw new IllegalArgumentException("Role is required");
        }
        String normalized = rawRole.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "MEMBER" -> HouseholdMember.Role.MEMBER;
            case "ADMIN" -> HouseholdMember.Role.ADMIN;
            default -> throw new IllegalArgumentException("Role must be MEMBER or ADMIN");
        };
    }

    private HouseholdDtos.JoinHouseholdResponse toJoinResponse(
            Household household,
            HouseholdMember member,
            Long walletId
    ) {
        return new HouseholdDtos.JoinHouseholdResponse(
                household.getId(),
                household.getName(),
                household.getCurrency(),
                household.getStatus().name(),
                member.getId(),
                member.getRole().name(),
                member.getStatus().name(),
                walletId,
                member.getJoinedAt()
        );
    }

    private HouseholdDtos.MemberResponse toMemberResponse(HouseholdMember member, User user) {
        return new HouseholdDtos.MemberResponse(
                member.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                member.getRole().name(),
                member.getStatus().name(),
                member.getJoinedAt()
        );
    }

    private HouseholdDtos.HouseholdResponse toResponse(
            Household household,
            HouseholdMember member,
            Long walletId
    ) {
        return new HouseholdDtos.HouseholdResponse(
                household.getId(),
                household.getName(),
                household.getCurrency(),
                household.getInviteCode(),
                household.getStatus().name(),
                member.getId(),
                member.getRole().name(),
                member.getStatus().name(),
                walletId,
                household.getCreatedAt()
        );
    }

    private String generateUniqueInviteCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder code = new StringBuilder(INVITE_CODE_LENGTH);
            for (int i = 0; i < INVITE_CODE_LENGTH; i++) {
                code.append(INVITE_CHARS.charAt(random.nextInt(INVITE_CHARS.length())));
            }
            String candidate = code.toString();
            if (!households.existsByInviteCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique invite code");
    }
}
