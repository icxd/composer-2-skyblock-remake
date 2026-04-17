package dev.icxd.skyblock.profile.command;

import dev.icxd.skyblock.SkyblockPlugin;
import dev.icxd.skyblock.island.IslandWorldManager;
import dev.icxd.skyblock.profile.model.Account;
import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.model.ProfileType;
import dev.icxd.skyblock.profile.model.SkyblockRank;
import dev.icxd.skyblock.profile.service.ProfileService;
import dev.icxd.skyblock.player.CombatTagTracker;
import dev.icxd.skyblock.utils.Color;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ProfileCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBCOMMANDS = List.of("list", "info", "create", "select", "rank");

    private final SkyblockPlugin plugin;
    private final ProfileService profileService;
    private final IslandWorldManager islandWorldManager;
    private final CombatTagTracker combatTagTracker;
    private final String defaultIslandTemplate;
    private final int switchCooldownSeconds;
    private final Map<UUID, Long> lastSwitchByPlayer;

    public ProfileCommand(
            SkyblockPlugin plugin,
            ProfileService profileService,
            IslandWorldManager islandWorldManager,
            CombatTagTracker combatTagTracker,
            String defaultIslandTemplate,
            int switchCooldownSeconds) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.islandWorldManager = islandWorldManager;
        this.combatTagTracker = combatTagTracker;
        this.defaultIslandTemplate = defaultIslandTemplate;
        this.switchCooldownSeconds = Math.max(0, switchCooldownSeconds);
        this.lastSwitchByPlayer = new ConcurrentHashMap<>();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> handleCommandAsync(player, args));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream()
                    .filter(sub -> sub.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2 && "select".equalsIgnoreCase(args[0])) {
            try {
                List<Profile> profiles = profileService.getProfiles(player.getUniqueId());
                return profiles.stream()
                        .map(profile -> profile.profileId().toString())
                        .filter(id -> id.startsWith(args[1]))
                        .toList();
            } catch (Exception ignored) {
                return List.of();
            }
        }

        if (args.length == 2 && "rank".equalsIgnoreCase(args[0])) {
            String prefix = args[1].toUpperCase(Locale.ROOT);
            return Arrays.stream(SkyblockRank.values())
                    .map(Enum::name)
                    .filter(name -> name.startsWith(prefix))
                    .toList();
        }

        return List.of();
    }

    private void handleCommandAsync(Player player, String[] args) {
        UUID playerId = player.getUniqueId();
        try {
            if (args.length == 0) {
                sendUsage(player);
                return;
            }

            String subcommand = args[0].toLowerCase(Locale.ROOT);
            switch (subcommand) {
                case "list" -> handleList(player, playerId);
                case "info" -> handleInfo(player, playerId);
                case "create" -> handleCreate(player, playerId, args);
                case "select" -> handleSelect(player, playerId, args);
                case "rank" -> handleRank(player, playerId, args);
                default -> sendUsage(player);
            }
        } catch (Exception exception) {
            send(player, "Command failed: " + exception.getMessage());
        }
    }

    private void handleList(Player player, UUID playerId) {
        Account account = profileService.getOrCreateAccount(playerId);
        List<Profile> profiles = profileService.getProfiles(playerId);
        if (profiles.isEmpty()) {
            send(player, "No profiles found. Use /profile create <name>.");
            return;
        }

        List<String> lines = new ArrayList<>();
        lines.add("Your profiles (rank " + account.rank().name() + ", max " + account.rank().maxProfiles() + "):");
        for (Profile profile : profiles) {
            String marker = profile.profileId().equals(account.selectedProfileId()) ? "*" : "-";
            lines.add(marker + " " + profile.cuteName() + " [" + profile.profileType().name() + "] ("
                    + profile.profileId() + ")");
        }
        send(player, lines.toArray(String[]::new));
    }

    private void handleInfo(Player player, UUID playerId) {
        Account account = profileService.getOrCreateAccount(playerId);
        Profile profile = profileService.getSelectedProfile(playerId).orElse(null);
        if (profile == null) {
            send(player, "No selected profile. Use /profile list and /profile select <id>.");
            return;
        }
        send(
                player,
                "Selected profile: " + profile.cuteName(),
                "Profile ID: " + profile.profileId(),
                "Profile type: " + profile.profileType().name(),
                "Can trade: " + profile.canTrade(),
                "Can use AH: " + profile.canUseAuctionHouse(),
                "Can use Bazaar: " + profile.canUseBazaar(),
                "Members: " + profile.members().size(),
                "Bank coins: " + profile.bankCoins(),
                "Tutorial pending: " + profile.hasFlag(ProfileService.FLAG_TUTORIAL_PENDING),
                "Active objective: " + (profile.activeObjectiveId() == null ? "none" : profile.activeObjectiveId()),
                "Completed objectives: " + profile.completedObjectives().size(),
                "Selected ID in account: " + account.selectedProfileId(),
                "Rank: " + account.rank().name(),
                "Max profiles: " + account.rank().maxProfiles());
    }

    private void handleCreate(Player player, UUID playerId, String[] args) {
        if (args.length < 2) {
            send(player, "Usage: /profile create <name> [normal|ironman|bingo]");
            return;
        }

        ProfileType profileType = ProfileType.NORMAL;
        int nameEndExclusive = args.length;
        String maybeType = args[args.length - 1].toUpperCase(Locale.ROOT);
        try {
            profileType = ProfileType.valueOf(maybeType);
            nameEndExclusive = args.length - 1;
        } catch (IllegalArgumentException ignored) {
            profileType = ProfileType.NORMAL;
        }

        if (nameEndExclusive <= 1) {
            send(player, "Profile name is required.");
            return;
        }

        String name = String.join(" ", Arrays.copyOfRange(args, 1, nameEndExclusive)).trim();
        Profile created = profileService.createProfile(playerId, name, defaultIslandTemplate, profileType);
        send(player, "Created and selected profile: " + created.cuteName() + " [" + created.profileType().name() + "] ("
                + created.profileId() + ")");
        islandWorldManager.teleportPlayerToIsland(player, created).whenComplete((teleported, throwable) -> {
            if (throwable != null || !Boolean.TRUE.equals(teleported)) {
                send(player, "Profile created, but island teleport failed.");
            }
        });
    }

    private void handleSelect(Player player, UUID playerId, String[] args) {
        if (args.length < 2) {
            send(player, "Usage: /profile select <profile-id>");
            return;
        }
        if (combatTagTracker.isTagged(playerId)) {
            send(player, "You cannot switch profiles in combat for another "
                    + combatTagTracker.remainingTagSeconds(playerId) + "s.");
            return;
        }

        if (isOnSwitchCooldown(playerId)) {
            send(player, "You can switch profiles again in " + remainingSwitchCooldownSeconds(playerId) + "s.");
            return;
        }

        UUID targetProfileId;
        try {
            targetProfileId = UUID.fromString(args[1]);
        } catch (IllegalArgumentException exception) {
            send(player, "Invalid profile id format.");
            return;
        }

        ProfileService.SelectProfileResult switchResult = profileService.selectProfile(playerId, targetProfileId);
        Profile selected = switchResult.profile();

        lastSwitchByPlayer.put(playerId, System.currentTimeMillis());
        send(
                player,
                switchResult.changedLine(),
                switchResult.profileIdLine());
        islandWorldManager.teleportPlayerToIsland(player, selected).whenComplete((teleported, throwable) -> {
            if (throwable != null || !Boolean.TRUE.equals(teleported)) {
                send(player, "Profile switched, but island teleport failed.");
                return;
            }
            send(player, "Teleported to profile island.");
        });
    }

    private void handleRank(Player player, UUID playerId, String[] args) {
        Account account = profileService.getOrCreateAccount(playerId);
        if (args.length < 2) {
            send(player,
                    "Current rank: " + account.rank().name() + " (max profiles: " + account.rank().maxProfiles() + ")");
            send(player, "Usage: /profile rank <"
                    + String.join("|", Arrays.stream(SkyblockRank.values()).map(Enum::name).toList()) + ">");
            return;
        }

        try {
            SkyblockRank rank = SkyblockRank.valueOf(args[1].toUpperCase(Locale.ROOT));
            profileService.setRank(playerId, rank);
            send(player, "Rank updated to " + rank.name() + ". Max profiles: " + rank.maxProfiles());
        } catch (IllegalArgumentException exception) {
            send(player, "Unknown rank. Try one of: "
                    + String.join(", ", Arrays.stream(SkyblockRank.values()).map(Enum::name).toList()));
        }
    }

    private boolean isOnSwitchCooldown(UUID playerId) {
        if (switchCooldownSeconds <= 0) {
            return false;
        }
        long lastSwitch = lastSwitchByPlayer.getOrDefault(playerId, 0L);
        long now = System.currentTimeMillis();
        return now - lastSwitch < switchCooldownSeconds * 1000L;
    }

    private long remainingSwitchCooldownSeconds(UUID playerId) {
        long lastSwitch = lastSwitchByPlayer.getOrDefault(playerId, 0L);
        long remainingMillis = switchCooldownSeconds * 1000L - (System.currentTimeMillis() - lastSwitch);
        if (remainingMillis <= 0L) {
            return 0L;
        }
        return (remainingMillis + 999L) / 1000L;
    }

    private void sendUsage(Player player) {
        send(
                player,
                "Usage:",
                "/profile list",
                "/profile info",
                "/profile create <name> [normal|ironman|bingo]",
                "/profile select <profile-id>",
                "/profile rank [rank]");
    }

    private void send(Player player, String... lines) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            for (String line : lines) {
                player.sendMessage(Color.legacy(line));
            }
        });
    }
}
