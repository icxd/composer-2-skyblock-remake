package dev.icxd.skyblock.player;

import dev.icxd.skyblock.SkyblockPlugin;
import dev.icxd.skyblock.profile.objective.ObjectiveDefinition;
import dev.icxd.skyblock.profile.objective.ObjectiveId;
import dev.icxd.skyblock.profile.objective.ObjectiveService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ObjectiveProgressListener implements Listener {
    private final SkyblockPlugin plugin;
    private final ObjectiveService objectiveService;
    private final List<ObjectiveProgressHandler> handlers;

    public ObjectiveProgressListener(
            SkyblockPlugin plugin,
            ObjectiveService objectiveService,
            List<ObjectiveProgressHandler> handlers) {
        this.plugin = plugin;
        this.objectiveService = objectiveService;
        this.handlers = List.copyOf(handlers);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            ObjectiveDefinition activeObjective = objectiveService.getActiveObjective(playerId).orElse(null);
            if (activeObjective == null) {
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    player.sendMessage("Current objective: " + activeObjective.description());
                }
            });
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Optional<ObjectiveId> matched = resolveBlockBreak(event);
        if (matched.isEmpty()) {
            return;
        }
        ObjectiveService.ObjectiveProgressResult result = objectiveService
                .progressObjective(event.getPlayer().getUniqueId(), matched.get())
                .orElse(null);
        if (result != null) {
            announceProgress(event.getPlayer(), result);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Optional<ObjectiveId> matched = resolveCraft(event);
        if (matched.isEmpty()) {
            return;
        }
        ObjectiveService.ObjectiveProgressResult result = objectiveService
                .progressObjective(player.getUniqueId(), matched.get())
                .orElse(null);
        if (result != null) {
            announceProgress(player, result);
        }
    }

    private Optional<ObjectiveId> resolveBlockBreak(BlockBreakEvent event) {
        for (ObjectiveProgressHandler handler : handlers) {
            Optional<ObjectiveId> id = handler.onBlockBreak(event);
            if (id.isPresent()) {
                return id;
            }
        }
        return Optional.empty();
    }

    private Optional<ObjectiveId> resolveCraft(CraftItemEvent event) {
        for (ObjectiveProgressHandler handler : handlers) {
            Optional<ObjectiveId> id = handler.onCraft(event);
            if (id.isPresent()) {
                return id;
            }
        }
        return Optional.empty();
    }

    private void announceProgress(Player player, ObjectiveService.ObjectiveProgressResult result) {
        player.sendMessage("Objective complete: " + result.completed().description());
        if (result.finished()) {
            player.sendMessage("All starter objectives complete.");
            return;
        }
        player.sendMessage("New objective: " + result.nextObjective().description());
    }
}
