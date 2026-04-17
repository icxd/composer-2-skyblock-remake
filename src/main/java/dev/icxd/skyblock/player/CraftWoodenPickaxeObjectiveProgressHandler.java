package dev.icxd.skyblock.player;

import dev.icxd.skyblock.profile.objective.ObjectiveId;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.CraftItemEvent;

import java.util.Optional;

public final class CraftWoodenPickaxeObjectiveProgressHandler implements ObjectiveProgressHandler {
    @Override
    public Optional<ObjectiveId> onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return Optional.empty();
        }
        if (event.getRecipe() == null || event.getRecipe().getResult().getType() != Material.WOODEN_PICKAXE) {
            return Optional.empty();
        }
        return Optional.of(ObjectiveId.CRAFT_WOODEN_PICKAXE);
    }
}
