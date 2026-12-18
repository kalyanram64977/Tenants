package com.household.household;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, Long> {

    @Query("""
        SELECT m FROM HouseholdMember m
        JOIN FETCH m.household h
        WHERE m.user.id = :userId AND m.status = :status
        ORDER BY h.id DESC
    """)
    List<HouseholdMember> findAllByUserIdAndStatusWithHousehold(
            @Param("userId") Long userId,
            @Param("status") HouseholdMember.Status status
    );

    @Query("""
        SELECT m FROM HouseholdMember m
        JOIN FETCH m.household h
        WHERE h.id = :householdId AND m.user.id = :userId AND m.status = :status
    """)
    Optional<HouseholdMember> findByHouseholdIdAndUserIdAndStatusWithHousehold(
            @Param("householdId") Long householdId,
            @Param("userId") Long userId,
            @Param("status") HouseholdMember.Status status
    );

    Optional<HouseholdMember> findByHouseholdIdAndUserId(Long householdId, Long userId);

    @Query("""
        SELECT m FROM HouseholdMember m
        JOIN FETCH m.user u
        WHERE m.household.id = :householdId
        ORDER BY m.id ASC
    """)
    List<HouseholdMember> findAllByHouseholdIdWithUser(@Param("householdId") Long householdId);

    @Query("""
        SELECT m FROM HouseholdMember m
        JOIN FETCH m.user u
        WHERE m.id = :memberId AND m.household.id = :householdId
    """)
    Optional<HouseholdMember> findByIdAndHouseholdIdWithUser(
            @Param("memberId") Long memberId,
            @Param("householdId") Long householdId
    );
}
