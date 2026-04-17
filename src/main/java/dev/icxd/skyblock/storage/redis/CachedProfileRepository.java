package dev.icxd.skyblock.storage.redis;

import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.repository.ProfileRepository;
import dev.icxd.skyblock.storage.serde.ProfileSerde;
import org.bson.Document;
import redis.clients.jedis.JedisPooled;

import java.util.Optional;
import java.util.UUID;

public final class CachedProfileRepository implements ProfileRepository {
    private final ProfileRepository backingRepository;
    private final JedisPooled jedis;
    private final int ttlSeconds;

    public CachedProfileRepository(ProfileRepository backingRepository, JedisPooled jedis, int ttlSeconds) {
        this.backingRepository = backingRepository;
        this.jedis = jedis;
        this.ttlSeconds = ttlSeconds;
    }

    @Override
    public Optional<Profile> findById(UUID profileId) {
        String key = cacheKey(profileId);
        String payload = jedis.get(key);
        if (payload != null) {
            return Optional.of(ProfileSerde.profileFromDocument(Document.parse(payload)));
        }

        Optional<Profile> profile = backingRepository.findById(profileId);
        profile.ifPresent(value -> jedis.setex(key, ttlSeconds, ProfileSerde.toDocument(value).toJson()));
        return profile;
    }

    @Override
    public Profile save(Profile profile) {
        Profile saved = backingRepository.save(profile);
        jedis.setex(cacheKey(profile.profileId()), ttlSeconds, ProfileSerde.toDocument(saved).toJson());
        return saved;
    }

    private String cacheKey(UUID profileId) {
        return "profile:" + profileId;
    }
}
