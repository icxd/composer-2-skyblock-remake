package dev.icxd.skyblock.profile.repository;

import dev.icxd.skyblock.profile.model.Account;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryAccountRepository implements AccountRepository {
    private final Map<UUID, Account> accountsByPlayerId = new ConcurrentHashMap<>();

    @Override
    public Optional<Account> findByPlayerId(UUID playerId) {
        return Optional.ofNullable(accountsByPlayerId.get(playerId));
    }

    @Override
    public Account save(Account account) {
        accountsByPlayerId.put(account.playerId(), account);
        return account;
    }
}
