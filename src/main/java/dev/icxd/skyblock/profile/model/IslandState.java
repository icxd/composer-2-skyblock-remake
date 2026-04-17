package dev.icxd.skyblock.profile.model;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class IslandState {
    private final UUID islandId;
    private final String templateKey;
    private final long seed;
    private String worldName;
    private double spawnX;
    private double spawnY;
    private double spawnZ;
    private float yaw;
    private float pitch;
    private final Map<String, Integer> upgrades;
    private Instant updatedAt;

    public IslandState(
            UUID islandId,
            String templateKey,
            long seed,
            String worldName,
            double spawnX,
            double spawnY,
            double spawnZ,
            float yaw,
            float pitch) {
        this(
                islandId,
                templateKey,
                seed,
                worldName,
                spawnX,
                spawnY,
                spawnZ,
                yaw,
                pitch,
                new HashMap<>(),
                Instant.now());
    }

    private IslandState(
            UUID islandId,
            String templateKey,
            long seed,
            String worldName,
            double spawnX,
            double spawnY,
            double spawnZ,
            float yaw,
            float pitch,
            Map<String, Integer> upgrades,
            Instant updatedAt) {
        this.islandId = islandId;
        this.templateKey = templateKey;
        this.seed = seed;
        this.worldName = worldName;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        this.spawnZ = spawnZ;
        this.yaw = yaw;
        this.pitch = pitch;
        this.upgrades = new HashMap<>(upgrades);
        this.updatedAt = updatedAt;
    }

    public static IslandState rehydrate(
            UUID islandId,
            String templateKey,
            long seed,
            String worldName,
            double spawnX,
            double spawnY,
            double spawnZ,
            float yaw,
            float pitch,
            Map<String, Integer> upgrades,
            Instant updatedAt) {
        return new IslandState(
                islandId,
                templateKey,
                seed,
                worldName,
                spawnX,
                spawnY,
                spawnZ,
                yaw,
                pitch,
                upgrades,
                updatedAt);
    }

    public UUID islandId() {
        return islandId;
    }

    public String templateKey() {
        return templateKey;
    }

    public long seed() {
        return seed;
    }

    public String worldName() {
        return worldName;
    }

    public double spawnX() {
        return spawnX;
    }

    public double spawnY() {
        return spawnY;
    }

    public double spawnZ() {
        return spawnZ;
    }

    public float yaw() {
        return yaw;
    }

    public float pitch() {
        return pitch;
    }

    public Map<String, Integer> upgrades() {
        return Collections.unmodifiableMap(upgrades);
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public void setSpawn(String worldName, double x, double y, double z, float yaw, float pitch) {
        this.worldName = worldName;
        this.spawnX = x;
        this.spawnY = y;
        this.spawnZ = z;
        this.yaw = yaw;
        this.pitch = pitch;
        touch();
    }

    public void setUpgradeLevel(String upgradeKey, int level) {
        upgrades.put(upgradeKey, level);
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
