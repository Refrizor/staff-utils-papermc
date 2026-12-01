package me.refrizor.vanish;

import java.util.Objects;
import java.util.UUID;

/** Persistent vanish state. A row exists only while vanish is enabled. */
public record VanishedPlayerRecord(UUID playerId, long flags, long createdAtMs) {
  public VanishedPlayerRecord {
    Objects.requireNonNull(playerId, "playerId");
  }
}
