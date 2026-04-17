package dev.icxd.skyblock.profile.model;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ProfileMember {
    private final UUID playerId;
    private ProfileRole role;
    private long purseCoins;
    private final Map<String, Long> skillExperience;
    private final Map<String, Integer> slayerLevels;
    private Instant joinedAt;
    private Instant updatedAt;

    public ProfileMember(UUID playerId, ProfileRole role) {
        this(playerId, role, 0L, new HashMap<>(), new HashMap<>(), Instant.now(), Instant.now());
    }

    private ProfileMember(
            UUID playerId,
            ProfileRole role,
            long purseCoins,
            Map<String, Long> skillExperience,
            Map<String, Integer> slayerLevels,
            Instant joinedAt,
            Instant updatedAt) {
        this.playerId = playerId;
        this.role = role;
        this.purseCoins = purseCoins;
        this.skillExperience = new HashMap<>(skillExperience);
        this.slayerLevels = new HashMap<>(slayerLevels);
        this.joinedAt = joinedAt;
        this.updatedAt = updatedAt;
    }

    public static ProfileMember rehydrate(
            UUID playerId,
            ProfileRole role,
            long purseCoins,
            Map<String, Long> skillExperience,
            Map<String, Integer> slayerLevels,
            Instant joinedAt,
            Instant updatedAt) {
        return new ProfileMember(
                playerId,
                role,
                purseCoins,
                skillExperience,
                slayerLevels,
                joinedAt,
                updatedAt);
    }

    public UUID playerId() {
        return playerId;
    }

    public ProfileRole role() {
        return role;
    }

    public long purseCoins() {
        return purseCoins;
    }

    public Map<String, Long> skillExperience() {
        return Collections.unmodifiableMap(skillExperience);
    }

    public Map<String, Integer> slayerLevels() {
        return Collections.unmodifiableMap(slayerLevels);
    }

    public Instant joinedAt() {
        return joinedAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public void setRole(ProfileRole role) {
        this.role = role;
        touch();
    }

    public void addCoins(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        this.purseCoins += amount;
        touch();
    }

    public void removeCoins(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        if (amount > purseCoins) {
            throw new IllegalArgumentException("Insufficient purse coins");
        }
        this.purseCoins -= amount;
        touch();
    }

    public void addSkillExperience(String skillType, long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        skillExperience.merge(skillType, amount, Long::sum);
        touch();
    }

    public void setSlayerLevel(String slayerType, int level) {
        if (level < 0) {
            throw new IllegalArgumentException("Level must be non-negative");
        }
        slayerLevels.put(slayerType, level);
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
