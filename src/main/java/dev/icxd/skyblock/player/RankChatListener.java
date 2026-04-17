package dev.icxd.skyblock.player;

import dev.icxd.skyblock.profile.model.SkyblockRank;
import dev.icxd.skyblock.profile.service.ProfileService;
import dev.icxd.skyblock.utils.Color;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class RankChatListener implements Listener {
    private final ProfileService profileService;

    public RankChatListener(ProfileService profileService) {
        this.profileService = profileService;
    }

    @EventHandler
    public void onAsyncChat(AsyncChatEvent event) {
        SkyblockRank rank;
        try {
            rank = profileService.getOrCreateAccount(event.getPlayer().getUniqueId()).rank();
        } catch (Exception ignored) {
            rank = SkyblockRank.DEFAULT;
        }

        final SkyblockRank finalRank = rank;
        event.renderer((source, sourceDisplayName, message, viewer) -> Component.empty()
                .append(Color.legacy(finalRank.prefix()))
                .append(Component.text(source.getName(), finalRank.nameColor()))
                .append(Component.text(": ", finalRank.chatColor()))
                .append(message));
    }
}
