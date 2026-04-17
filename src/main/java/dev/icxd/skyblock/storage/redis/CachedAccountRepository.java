package dev.icxd.skyblock.storage.redis;

import dev.icxd.skyblock.profile.model.Account;
import dev.icxd.skyblock.profile.repository.AccountRepository;
import dev.icxd.skyblock.storage.serde.ProfileSerde;
import org.bson.Document;
import redis.clients.jedis.JedisPooled;

import java.util.Optional;
import java.util.UUID;

public final class CachedAccountRepository implements AccountRepository {
    private final AccountRepository backingRepository;
    private final JedisPooled jedis;
    private final int ttlSeconds;

    public CachedAccountRepository(AccountRepository backingRepository, JedisPooled jedis, int ttlSeconds) {
        this.backingRepository = backingRepository;
        this.jedis = jedis;
        this.ttlSeconds = ttlSeconds;
    }

    @Override
    public Optional<Account> findByPlayerId(UUID playerId) {
        String key = cacheKey(playerId);
        String payload = jedis.get(key);
        if (payload != null) {
            return Optional.of(ProfileSerde.accountFromDocument(Document.parse(payload)));
        }

        Optional<Account> account = backingRepository.findByPlayerId(playerId);
        account.ifPresent(value -> jedis.setex(key, ttlSeconds, ProfileSerde.toDocument(value).toJson()));
        return account;
    }

    @Override
    public Account save(Account account) {
        Account saved = backingRepository.save(account);
        jedis.setex(cacheKey(account.playerId()), ttlSeconds, ProfileSerde.toDocument(saved).toJson());
        return saved;
    }

    private String cacheKey(UUID playerId) {
        return "account:" + playerId;
    }
}
