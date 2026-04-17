package dev.icxd.skyblock.profile.repository;

import dev.icxd.skyblock.profile.model.Profile;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryProfileRepository implements ProfileRepository {
    private final Map<UUID, Profile> profilesById = new ConcurrentHashMap<>();

    @Override
    public Optional<Profile> findById(UUID profileId) {
        return Optional.ofNullable(profilesById.get(profileId));
    }

    @Override
    public Profile save(Profile profile) {
        profilesById.put(profile.profileId(), profile);
        return profile;
    }
}
