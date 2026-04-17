package dev.icxd.skyblock.storage.serde;

import dev.icxd.skyblock.profile.model.Account;
import dev.icxd.skyblock.profile.model.EconomyLedgerEntry;
import dev.icxd.skyblock.profile.model.IslandState;
import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.model.ProfileMember;
import dev.icxd.skyblock.profile.model.ProfileRole;
import dev.icxd.skyblock.profile.model.ProfileType;
import dev.icxd.skyblock.profile.model.SkyblockRank;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ProfileSerde {
    private ProfileSerde() {
    }

    public static Document toDocument(Account account) {
        return new Document("_id", account.playerId().toString())
                .append("playerId", account.playerId().toString())
                .append("createdAt", account.createdAt().toString())
                .append("updatedAt", account.updatedAt().toString())
                .append("rank", account.rank().name())
                .append("selectedProfileId",
                        account.selectedProfileId() == null ? null : account.selectedProfileId().toString())
                .append("profileIds", account.profileIds().stream().map(UUID::toString).toList());
    }

    public static Account accountFromDocument(Document document) {
        UUID playerId = parseUuid(document.getString("playerId"));
        Instant createdAt = parseInstant(document.getString("createdAt"), Instant.now());
        Instant updatedAt = parseInstant(document.getString("updatedAt"), createdAt);
        SkyblockRank rank = parseRank(document.getString("rank"));
        String selectedProfileRaw = document.getString("selectedProfileId");
        UUID selectedProfileId = selectedProfileRaw == null ? null : parseUuid(selectedProfileRaw);
        Set<UUID> profileIds = new LinkedHashSet<>();
        for (String profileId : stringList(document.get("profileIds"))) {
            profileIds.add(parseUuid(profileId));
        }
        return Account.rehydrate(playerId, createdAt, updatedAt, rank, selectedProfileId, profileIds);
    }

    public static Document toDocument(Profile profile) {
        return new Document("_id", profile.profileId().toString())
                .append("profileId", profile.profileId().toString())
                .append("cuteName", profile.cuteName())
                .append("profileType", profile.profileType().name())
                .append("schemaVersion", profile.schemaVersion())
                .append("createdAt", profile.createdAt().toString())
                .append("updatedAt", profile.updatedAt().toString())
                .append("bankCoins", profile.bankCoins())
                .append("islandState", toDocument(profile.islandState()))
                .append("flags", new Document(profile.flags()))
                .append("activeObjectiveId", profile.activeObjectiveId())
                .append("completedObjectives", new ArrayList<>(profile.completedObjectives()))
                .append("members", profile.members().values().stream().map(ProfileSerde::toDocument).toList())
                .append("bankLedger", profile.bankLedger().stream().map(ProfileSerde::toDocument).toList());
    }

    public static Profile profileFromDocument(Document document) {
        UUID profileId = parseUuid(document.getString("profileId"));
        String cuteName = document.getString("cuteName");
        ProfileType profileType = parseProfileType(document.getString("profileType"));
        int schemaVersion = numberAsInt(document.get("schemaVersion"), 1);
        Instant createdAt = parseInstant(document.getString("createdAt"), Instant.now());
        Instant updatedAt = parseInstant(document.getString("updatedAt"), createdAt);
        long bankCoins = numberAsLong(document.get("bankCoins"), 0L);

        Document islandStateDoc = document.get("islandState", Document.class);
        IslandState islandState = islandFromDocument(islandStateDoc);
        Map<String, Boolean> flags = new LinkedHashMap<>();
        Document flagsDoc = document.get("flags", Document.class);
        if (flagsDoc != null) {
            for (Map.Entry<String, Object> entry : flagsDoc.entrySet()) {
                flags.put(entry.getKey(), Boolean.TRUE.equals(entry.getValue()));
            }
        }
        String activeObjectiveId = document.getString("activeObjectiveId");
        Set<String> completedObjectives = new LinkedHashSet<>(stringList(document.get("completedObjectives")));

        Map<UUID, ProfileMember> members = new LinkedHashMap<>();
        for (Document memberDocument : documentList(document.get("members"))) {
            ProfileMember member = profileMemberFromDocument(memberDocument);
            members.put(member.playerId(), member);
        }

        List<EconomyLedgerEntry> bankLedger = new ArrayList<>();
        for (Document ledgerDocument : documentList(document.get("bankLedger"))) {
            bankLedger.add(ledgerEntryFromDocument(ledgerDocument));
        }

        return Profile.rehydrate(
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

    private static Document toDocument(IslandState islandState) {
        return new Document("islandId", islandState.islandId().toString())
                .append("templateKey", islandState.templateKey())
                .append("seed", islandState.seed())
                .append("worldName", islandState.worldName())
                .append("spawnX", islandState.spawnX())
                .append("spawnY", islandState.spawnY())
                .append("spawnZ", islandState.spawnZ())
                .append("yaw", islandState.yaw())
                .append("pitch", islandState.pitch())
                .append("upgrades", new Document(islandState.upgrades()))
                .append("updatedAt", islandState.updatedAt().toString());
    }

    private static IslandState islandFromDocument(Document document) {
        if (document == null) {
            return new IslandState(
                    UUID.randomUUID(),
                    "starter",
                    System.nanoTime(),
                    "world",
                    0.5D,
                    100.0D,
                    0.5D,
                    0.0F,
                    0.0F);
        }
        UUID islandId = parseUuid(document.getString("islandId"));
        String templateKey = document.getString("templateKey");
        long seed = numberAsLong(document.get("seed"), 0L);
        String worldName = document.getString("worldName");
        double spawnX = numberAsDouble(document.get("spawnX"), 0.0D);
        double spawnY = numberAsDouble(document.get("spawnY"), 0.0D);
        double spawnZ = numberAsDouble(document.get("spawnZ"), 0.0D);
        float yaw = (float) numberAsDouble(document.get("yaw"), 0.0D);
        float pitch = (float) numberAsDouble(document.get("pitch"), 0.0D);
        Map<String, Integer> upgrades = new HashMap<>();
        Document upgradesDoc = document.get("upgrades", Document.class);
        if (upgradesDoc != null) {
            for (Map.Entry<String, Object> entry : upgradesDoc.entrySet()) {
                upgrades.put(entry.getKey(), numberAsInt(entry.getValue(), 0));
            }
        }
        Instant updatedAt = parseInstant(document.getString("updatedAt"), Instant.now());

        return IslandState.rehydrate(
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

    private static Document toDocument(ProfileMember member) {
        return new Document("playerId", member.playerId().toString())
                .append("role", member.role().name())
                .append("purseCoins", member.purseCoins())
                .append("skillExperience", new Document(member.skillExperience()))
                .append("slayerLevels", new Document(member.slayerLevels()))
                .append("joinedAt", member.joinedAt().toString())
                .append("updatedAt", member.updatedAt().toString());
    }

    private static ProfileMember profileMemberFromDocument(Document document) {
        UUID playerId = parseUuid(document.getString("playerId"));
        ProfileRole role = ProfileRole.valueOf(document.getString("role"));
        long purseCoins = numberAsLong(document.get("purseCoins"), 0L);
        Map<String, Long> skillExperience = new HashMap<>();
        Document skillDoc = document.get("skillExperience", Document.class);
        if (skillDoc != null) {
            for (Map.Entry<String, Object> entry : skillDoc.entrySet()) {
                skillExperience.put(entry.getKey(), numberAsLong(entry.getValue(), 0L));
            }
        }
        Map<String, Integer> slayerLevels = new HashMap<>();
        Document slayerDoc = document.get("slayerLevels", Document.class);
        if (slayerDoc != null) {
            for (Map.Entry<String, Object> entry : slayerDoc.entrySet()) {
                slayerLevels.put(entry.getKey(), numberAsInt(entry.getValue(), 0));
            }
        }
        Instant joinedAt = parseInstant(document.getString("joinedAt"), Instant.now());
        Instant updatedAt = parseInstant(document.getString("updatedAt"), joinedAt);

        return ProfileMember.rehydrate(
                playerId,
                role,
                purseCoins,
                skillExperience,
                slayerLevels,
                joinedAt,
                updatedAt);
    }

    private static Document toDocument(EconomyLedgerEntry entry) {
        return new Document("profileId", entry.profileId().toString())
                .append("actorId", entry.actorId().toString())
                .append("source", entry.source())
                .append("amount", entry.amount())
                .append("createdAt", entry.createdAt().toString());
    }

    private static EconomyLedgerEntry ledgerEntryFromDocument(Document document) {
        return new EconomyLedgerEntry(
                parseUuid(document.getString("profileId")),
                parseUuid(document.getString("actorId")),
                document.getString("source"),
                numberAsLong(document.get("amount"), 0L),
                parseInstant(document.getString("createdAt"), Instant.now()));
    }

    private static UUID parseUuid(String value) {
        return UUID.fromString(value);
    }

    private static SkyblockRank parseRank(String value) {
        if (value == null || value.isBlank()) {
            return SkyblockRank.DEFAULT;
        }
        return SkyblockRank.valueOf(value);
    }

    private static ProfileType parseProfileType(String value) {
        if (value == null || value.isBlank()) {
            return ProfileType.NORMAL;
        }
        return ProfileType.valueOf(value);
    }

    private static Instant parseInstant(String value, Instant fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return Instant.parse(value);
    }

    private static long numberAsLong(Object value, long fallback) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return fallback;
    }

    private static int numberAsInt(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return fallback;
    }

    private static double numberAsDouble(Object value, double fallback) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return fallback;
    }

    @SuppressWarnings("unchecked")
    private static List<String> stringList(Object value) {
        if (value instanceof List<?> list) {
            return (List<String>) list;
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private static List<Document> documentList(Object value) {
        if (value instanceof List<?> list) {
            return (List<Document>) list;
        }
        return List.of();
    }
}
