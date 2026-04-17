package dev.icxd.skyblock.player;

import dev.icxd.skyblock.profile.objective.ObjectiveId;
import org.bukkit.Tag;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.Optional;

public final class BreakLogObjectiveProgressHandler implements ObjectiveProgressHandler {
    @Override
    public Optional<ObjectiveId> onBlockBreak(BlockBreakEvent event) {
        if (!Tag.LOGS.isTagged(event.getBlock().getType())) {
            return Optional.empty();
        }
        return Optional.of(ObjectiveId.BREAK_LOG);
    }
}
