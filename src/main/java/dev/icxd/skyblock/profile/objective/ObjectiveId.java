package dev.icxd.skyblock.profile.objective;

import java.util.Locale;
import java.util.Optional;

/**
 * Stable persistence keys for objectives. Descriptions and ordering belong in
 * {@link ObjectiveRegistry}.
 */
public enum ObjectiveId {
    BREAK_LOG("break_log"),
    CRAFT_TABLE("craft_table"),
    CRAFT_WOODEN_PICKAXE("craft_wooden_pickaxe");

    private final String key;

    ObjectiveId(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<ObjectiveId> fromKey(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        String normalized = key.toLowerCase(Locale.ROOT);
        for (ObjectiveId objectiveId : values()) {
            if (objectiveId.key.equals(normalized)) {
                return Optional.of(objectiveId);
            }
        }
        return Optional.empty();
    }
}
