package me.refrizor.player;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record StaffPlayer(UUID mojangId, String mojangUsername, String role, long addedAtMs, UUID addedByMojangId) {
  public StaffPlayer(
      UUID mojangId,
      String mojangUsername,
      String role,
      long addedAtMs,
      @Nullable UUID addedByMojangId) {
    this.mojangId = mojangId;
    this.mojangUsername = mojangUsername;
    this.role = role;
    this.addedAtMs = addedAtMs;
    this.addedByMojangId = addedByMojangId;
  }
}
