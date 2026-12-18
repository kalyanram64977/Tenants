package com.household.household;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByHouseholdId(Long householdId);
    List<Wallet> findByHouseholdIdIn(Collection<Long> householdIds);
}
