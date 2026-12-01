package me.refrizor.messages;

public enum MessageKey {
  NO_PERMISSION("common.no-permission", false),
  PLAYER_ONLY("common.player-only", false),
  INTERNAL_ERROR("common.internal-error", false),

  FLIGHT_ENABLED("commands.flight.enabled", true),
  FLIGHT_DISABLED("commands.flight.disabled", true),

  VANISH_ENABLED("commands.vanish.enabled", true),
  VANISH_DISABLED("commands.vanish.disabled", true),
  VANISH_NOT_REGISTERED("commands.vanish.not-registered", false),
  VANISH_USAGE("commands.vanish.usage", false),
  VANISH_ERROR("commands.vanish.error", false);

  private final String path;
  private final boolean successful;

  MessageKey(String path, boolean successful) {
    this.path = path;
    this.successful = successful;
  }

  public String path() {
    return path;
  }

  public boolean successful() {
    return successful;
  }
}
