package dev.icxd.skyblock.profile.repository;

import dev.icxd.skyblock.profile.model.Account;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {
    Optional<Account> findByPlayerId(UUID playerId);

    Account save(Account account);
}
