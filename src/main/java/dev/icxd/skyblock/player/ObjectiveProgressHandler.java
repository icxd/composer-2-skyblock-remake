package dev.icxd.skyblock.player;

import dev.icxd.skyblock.profile.objective.ObjectiveId;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.CraftItemEvent;

import java.util.Optional;

public interface ObjectiveProgressHandler {
    default Optional<ObjectiveId> onBlockBreak(BlockBreakEvent event) {
        return Optional.empty();
    }

    default Optional<ObjectiveId> onCraft(CraftItemEvent event) {
        return Optional.empty();
    }
}
