package dev.icxd.skyblock.profile.model;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class Account {
    private final UUID playerId;
    private final Instant createdAt;
    private Instant updatedAt;
    private SkyblockRank rank;
    private UUID selectedProfileId;
    private final Set<UUID> profileIds;

    public Account(UUID playerId) {
        this(playerId, Instant.now(), Instant.now(), SkyblockRank.DEFAULT, null, new LinkedHashSet<>());
    }

    private Account(
            UUID playerId,
            Instant createdAt,
            Instant updatedAt,
            SkyblockRank rank,
            UUID selectedProfileId,
            Set<UUID> profileIds) {
        this.playerId = playerId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.rank = rank;
        this.selectedProfileId = selectedProfileId;
        this.profileIds = new LinkedHashSet<>(profileIds);
    }

    public static Account rehydrate(
            UUID playerId,
            Instant createdAt,
            Instant updatedAt,
            SkyblockRank rank,
            UUID selectedProfileId,
            Set<UUID> profileIds) {
        return new Account(playerId, createdAt, updatedAt, rank, selectedProfileId, profileIds);
    }

    public UUID playerId() {
        return playerId;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public SkyblockRank rank() {
        return rank;
    }

    public UUID selectedProfileId() {
        return selectedProfileId;
    }

    public Set<UUID> profileIds() {
        return Collections.unmodifiableSet(profileIds);
    }

    public void addProfile(UUID profileId) {
        profileIds.add(profileId);
        if (selectedProfileId == null) {
            selectedProfileId = profileId;
        }
        touch();
    }

    public void removeProfile(UUID profileId) {
        profileIds.remove(profileId);
        if (profileId.equals(selectedProfileId)) {
            selectedProfileId = profileIds.stream().findFirst().orElse(null);
        }
        touch();
    }

    public void selectProfile(UUID profileId) {
        if (!profileIds.contains(profileId)) {
            throw new IllegalArgumentException("Account does not own this profile");
        }
        this.selectedProfileId = profileId;
        touch();
    }

    public void setRank(SkyblockRank rank) {
        this.rank = rank;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
