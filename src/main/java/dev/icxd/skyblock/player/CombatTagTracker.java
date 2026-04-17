package dev.icxd.skyblock.player;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CombatTagTracker implements Listener {
    private final long tagDurationMillis;
    private final Map<UUID, Long> taggedUntilByPlayer;

    public CombatTagTracker(long tagDurationSeconds) {
        this.tagDurationMillis = Math.max(0L, tagDurationSeconds) * 1000L;
        this.taggedUntilByPlayer = new ConcurrentHashMap<>();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (tagDurationMillis == 0L) {
            return;
        }

        if (event.getEntity() instanceof Player damagedPlayer) {
            tag(damagedPlayer.getUniqueId());
        }

        Player attackingPlayer = resolvePlayerAttacker(event.getDamager());
        if (attackingPlayer != null) {
            tag(attackingPlayer.getUniqueId());
        }
    }

    public boolean isTagged(UUID playerId) {
        long now = System.currentTimeMillis();
        Long taggedUntil = taggedUntilByPlayer.get(playerId);
        if (taggedUntil == null) {
            return false;
        }
        if (taggedUntil <= now) {
            taggedUntilByPlayer.remove(playerId);
            return false;
        }
        return true;
    }

    public long remainingTagSeconds(UUID playerId) {
        long now = System.currentTimeMillis();
        long taggedUntil = taggedUntilByPlayer.getOrDefault(playerId, 0L);
        if (taggedUntil <= now) {
            return 0L;
        }
        return (taggedUntil - now + 999L) / 1000L;
    }

    private void tag(UUID playerId) {
        taggedUntilByPlayer.put(playerId, System.currentTimeMillis() + tagDurationMillis);
    }

    private Player resolvePlayerAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        return null;
    }
}
