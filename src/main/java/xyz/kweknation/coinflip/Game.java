package xyz.kweknation.coinflip;

import java.util.UUID;

/** An open (waiting for an opponent) coinflip. The owner's wager is held in escrow. */
public record Game(int id, UUID owner, String ownerName, Side side, long amount, long created) {
}
