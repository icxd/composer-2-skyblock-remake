package dev.icxd.skyblock.player;

import dev.icxd.skyblock.profile.objective.ObjectiveId;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.CraftItemEvent;

import java.util.Optional;

public final class CraftCraftingTableObjectiveProgressHandler implements ObjectiveProgressHandler {
    @Override
    public Optional<ObjectiveId> onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return Optional.empty();
        }
        if (event.getRecipe() == null || event.getRecipe().getResult().getType() != Material.CRAFTING_TABLE) {
            return Optional.empty();
        }
        return Optional.of(ObjectiveId.CRAFT_TABLE);
    }
}
