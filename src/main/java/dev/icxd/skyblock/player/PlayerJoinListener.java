package dev.icxd.skyblock.player;

import dev.icxd.skyblock.SkyblockPlugin;
import dev.icxd.skyblock.island.IslandWorldManager;
import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.service.ProfileService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public final class PlayerJoinListener implements Listener {
    private final SkyblockPlugin plugin;
    private final ProfileService profileService;
    private final IslandWorldManager islandWorldManager;
    private final String defaultProfileName;
    private final String defaultIslandTemplate;

    public PlayerJoinListener(
            SkyblockPlugin plugin,
            ProfileService profileService,
            IslandWorldManager islandWorldManager,
            String defaultProfileName,
            String defaultIslandTemplate) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.islandWorldManager = islandWorldManager;
        this.defaultProfileName = defaultProfileName;
        this.defaultIslandTemplate = defaultIslandTemplate;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                ProfileService.JoinInitializationResult result = profileService.initializeProfileForJoin(
                        playerId,
                        defaultProfileName,
                        defaultIslandTemplate);
                Bukkit.getScheduler().runTask(plugin, () -> finishJoinFlow(playerId, result));
            } catch (Exception exception) {
                plugin.getLogger()
                        .warning("Failed to initialize profile for " + playerId + ": " + exception.getMessage());
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player online = Bukkit.getPlayer(playerId);
                    if (online != null) {
                        online.sendMessage("Failed to load your Skyblock profile. Please rejoin.");
                    }
                });
            }
        });
    }

    private void finishJoinFlow(UUID playerId, ProfileService.JoinInitializationResult result) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return;
        }

        Profile profile = result.profile();
        islandWorldManager.teleportPlayerToIsland(player, profile).whenComplete((teleported, throwable) -> {
            if (throwable != null || !Boolean.TRUE.equals(teleported)) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.sendMessage("Failed to teleport to your island.");
                    }
                });
            }
        });

        if (result.createdNewProfile()) {
            player.sendMessage("Welcome to Skyblock! Your first profile is ready.");
            player.sendMessage("Tutorial started. Follow your objectives to unlock the hub.");
        } else if (profile.hasFlag(ProfileService.FLAG_TUTORIAL_PENDING)) {
            player.sendMessage("Welcome back! Continue your Skyblock tutorial.");
        } else {
            player.sendMessage("Profile loaded: " + profile.cuteName());
        }
    }
}
