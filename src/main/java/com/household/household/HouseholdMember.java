package com.household.household;

import com.household.auth.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
    name = "household_members",
    uniqueConstraints = @UniqueConstraint(columnNames = {"household_id", "user_id"})
)
public class HouseholdMember {

    public enum Role {
        OWNER, ADMIN, MEMBER
    }

    public enum Status {
        INVITED, ACTIVE, LEFT, REMOVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "household_id", nullable = false)
    private Household household;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "joined_at")
    private Instant joinedAt;

    protected HouseholdMember() {
    }

    public HouseholdMember(Household household, User user, Role role, Status status, Instant joinedAt) {
        this.household = household;
        this.user = user;
        this.role = role;
        this.status = status;
        this.joinedAt = joinedAt;
    }

    public Long getId() {
        return id;
    }

    public Household getHousehold() {
        return household;
    }

    public User getUser() {
        return user;
    }

    public Role getRole() {
        return role;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public void reactivate(Role role, Instant joinedAt) {
        this.role = role;
        this.status = Status.ACTIVE;
        this.joinedAt = joinedAt;
    }

    public void invite(Role role) {
        this.role = role;
        this.status = Status.INVITED;
        this.joinedAt = null;
    }

    public void accept(Instant joinedAt) {
        this.status = Status.ACTIVE;
        this.joinedAt = joinedAt;
    }

    public void updateRole(Role role) {
        this.role = role;
    }

    public void markLeft() {
        this.status = Status.LEFT;
    }

    public void markRemoved() {
        this.status = Status.REMOVED;
    }
}
