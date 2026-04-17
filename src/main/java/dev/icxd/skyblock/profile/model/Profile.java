package dev.icxd.skyblock.profile.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class Profile {
    private final UUID profileId;
    private String cuteName;
    private final ProfileType profileType;
    private final int schemaVersion;
    private final Instant createdAt;
    private Instant updatedAt;
    private long bankCoins;
    private final IslandState islandState;
    private final Map<UUID, ProfileMember> members;
    private final Map<String, Boolean> flags;
    private String activeObjectiveId;
    private final Set<String> completedObjectives;
    private final List<EconomyLedgerEntry> bankLedger;

    public Profile(
            UUID profileId,
            String cuteName,
            ProfileType profileType,
            int schemaVersion,
            IslandState islandState,
            ProfileMember owner) {
        this(
                profileId,
                cuteName,
                profileType,
                schemaVersion,
                Instant.now(),
                Instant.now(),
                0L,
                islandState,
                new LinkedHashMap<>(),
                new LinkedHashMap<>(),
                null,
                new LinkedHashSet<>(),
                new ArrayList<>());
        this.members.put(owner.playerId(), owner);
    }

    private Profile(
            UUID profileId,
            String cuteName,
            ProfileType profileType,
            int schemaVersion,
            Instant createdAt,
            Instant updatedAt,
            long bankCoins,
            IslandState islandState,
            Map<UUID, ProfileMember> members,
            Map<String, Boolean> flags,
            String activeObjectiveId,
            Set<String> completedObjectives,
            List<EconomyLedgerEntry> bankLedger) {
        this.profileId = profileId;
        this.cuteName = cuteName;
        this.profileType = profileType;
        this.schemaVersion = schemaVersion;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.bankCoins = bankCoins;
        this.islandState = islandState;
        this.members = new LinkedHashMap<>(members);
        this.flags = new LinkedHashMap<>(flags);
        this.activeObjectiveId = activeObjectiveId;
        this.completedObjectives = new LinkedHashSet<>(completedObjectives);
        this.bankLedger = new ArrayList<>(bankLedger);
    }

    public static Profile rehydrate(
            UUID profileId,
            String cuteName,
            ProfileType profileType,
            int schemaVersion,
            Instant createdAt,
            Instant updatedAt,
            long bankCoins,
            IslandState islandState,
            Map<UUID, ProfileMember> members,
            Map<String, Boolean> flags,
            String activeObjectiveId,
            Set<String> completedObjectives,
            List<EconomyLedgerEntry> bankLedger) {
        return new Profile(
                profileId,
                cuteName,
                profileType,
                schemaVersion,
                createdAt,
                updatedAt,
                bankCoins,
                islandState,
                members,
                flags,
                activeObjectiveId,
                completedObjectives,
                bankLedger);
    }

    public UUID profileId() {
        return profileId;
    }

    public String cuteName() {
        return cuteName;
    }

    public ProfileType profileType() {
        return profileType;
    }

    public int schemaVersion() {
        return schemaVersion;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public long bankCoins() {
        return bankCoins;
    }

    public IslandState islandState() {
        return islandState;
    }

    public Map<UUID, ProfileMember> members() {
        return Collections.unmodifiableMap(members);
    }

    public List<EconomyLedgerEntry> bankLedger() {
        return Collections.unmodifiableList(bankLedger);
    }

    public Map<String, Boolean> flags() {
        return Collections.unmodifiableMap(flags);
    }

    public String activeObjectiveId() {
        return activeObjectiveId;
    }

    public Set<String> completedObjectives() {
        return Collections.unmodifiableSet(completedObjectives);
    }

    public boolean canTrade() {
        return profileType.canTrade();
    }

    public boolean canUseAuctionHouse() {
        return profileType.canUseAuctionHouse();
    }

    public boolean canUseBazaar() {
        return profileType.canUseBazaar();
    }

    public boolean temporary() {
        return profileType.temporary();
    }

    public void rename(String newCuteName) {
        if (newCuteName == null || newCuteName.isBlank()) {
            throw new IllegalArgumentException("Profile name cannot be blank");
        }
        this.cuteName = newCuteName;
        touch();
    }

    public Optional<ProfileMember> getMember(UUID playerId) {
        return Optional.ofNullable(members.get(playerId));
    }

    public void addMember(ProfileMember member) {
        if (members.containsKey(member.playerId())) {
            throw new IllegalArgumentException("Player already in profile");
        }
        members.put(member.playerId(), member);
        touch();
    }

    public void removeMember(UUID playerId) {
        ProfileMember removed = members.remove(playerId);
        if (removed == null) {
            return;
        }
        boolean hasOwner = members.values().stream().anyMatch(member -> member.role() == ProfileRole.OWNER);
        if (!hasOwner && !members.isEmpty()) {
            ProfileMember nextOwner = members.values().iterator().next();
            nextOwner.setRole(ProfileRole.OWNER);
        }
        touch();
    }

    public void depositToBank(UUID actorId, long amount, String source) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        this.bankCoins += amount;
        bankLedger.add(new EconomyLedgerEntry(profileId, actorId, source, amount, Instant.now()));
        touch();
    }

    public void withdrawFromBank(UUID actorId, long amount, String source) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        if (amount > bankCoins) {
            throw new IllegalArgumentException("Insufficient bank coins");
        }
        this.bankCoins -= amount;
        bankLedger.add(new EconomyLedgerEntry(profileId, actorId, source, -amount, Instant.now()));
        touch();
    }

    public boolean hasFlag(String key) {
        return flags.getOrDefault(key, false);
    }

    public void setFlag(String key, boolean value) {
        flags.put(key, value);
        touch();
    }

    public void setActiveObjectiveId(String activeObjectiveId) {
        this.activeObjectiveId = activeObjectiveId;
        touch();
    }

    public boolean isObjectiveCompleted(String objectiveId) {
        return completedObjectives.contains(objectiveId);
    }

    public void completeObjective(String objectiveId) {
        completedObjectives.add(objectiveId);
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
