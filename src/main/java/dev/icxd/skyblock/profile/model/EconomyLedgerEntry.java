package dev.icxd.skyblock.profile.model;

import java.time.Instant;
import java.util.UUID;

public record EconomyLedgerEntry(
                UUID profileId,
                UUID actorId,
                String source,
                long amount,
                Instant createdAt) {
}
