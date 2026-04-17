package dev.icxd.skyblock.profile.objective;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ObjectiveRegistry {
    private final List<ObjectiveDefinition> objectives;
    private final Map<ObjectiveId, ObjectiveDefinition> definitionsById;

    public ObjectiveRegistry(List<ObjectiveDefinition> objectives) {
        if (objectives == null || objectives.isEmpty()) {
            throw new IllegalArgumentException("At least one objective must be registered");
        }
        this.objectives = List.copyOf(objectives);
        this.definitionsById = this.objectives.stream()
                .collect(Collectors.toUnmodifiableMap(ObjectiveDefinition::id, Function.identity()));
    }

    public static ObjectiveRegistry starterObjectives() {
        return new ObjectiveRegistry(List.of(
                new ObjectiveDefinition(ObjectiveId.BREAK_LOG, "Break a log on your island"),
                new ObjectiveDefinition(ObjectiveId.CRAFT_TABLE, "Craft a crafting table"),
                new ObjectiveDefinition(ObjectiveId.CRAFT_WOODEN_PICKAXE, "Craft a wooden pickaxe")));
    }

    public ObjectiveDefinition first() {
        return objectives.getFirst();
    }

    public Optional<ObjectiveDefinition> get(ObjectiveId objectiveId) {
        return Optional.ofNullable(definitionsById.get(objectiveId));
    }

    public Optional<ObjectiveDefinition> fromKey(String key) {
        return ObjectiveId.fromKey(key).flatMap(this::get);
    }

    public ObjectiveDefinition next(ObjectiveId objectiveId) {
        ObjectiveDefinition current = definitionsById.get(objectiveId);
        if (current == null) {
            return null;
        }
        int currentIndex = objectives.indexOf(current);
        if (currentIndex < 0) {
            return null;
        }
        int nextIndex = currentIndex + 1;
        if (nextIndex >= objectives.size()) {
            return null;
        }
        return objectives.get(nextIndex);
    }
}
