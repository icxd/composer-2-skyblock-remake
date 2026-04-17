package dev.icxd.skyblock.profile.repository;

import dev.icxd.skyblock.profile.model.Profile;

import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository {
    Optional<Profile> findById(UUID profileId);

    Profile save(Profile profile);
}
