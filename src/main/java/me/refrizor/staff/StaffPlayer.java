package me.refrizor.staff;

import org.eclipse.sisu.Nullable;

import java.util.UUID;

public class StaffPlayer {
  private final UUID mojangId;
  private final String mojangUsername;
  private final String role;
  private final long addedAtMs;
  private final UUID addedByMojangId;

  public StaffPlayer(UUID mojangId, String mojangUsername, String role, long addedAtMs, @Nullable UUID addedByMojangId) {
    this.mojangId = mojangId;
    this.mojangUsername = mojangUsername;
    this.role = role;
    this.addedAtMs = addedAtMs;
    this.addedByMojangId = addedByMojangId;
  }

  public UUID getMojangId() {
    return mojangId;
  }

  public String getMojangUsername() {
    return mojangUsername;
  }

  public String getRole() {
    return role;
  }

  public long getAddedAtMs() {
    return addedAtMs;
  }

  public UUID getAddedByMojangId() {
    return addedByMojangId;
  }
}
