package me.refrizor;

/*
TODO: To be be implemented./
 */

public class EventRegistry {
  @SuppressWarnings("unused")
  private final StaffToolsPlugin plugin;

  public EventRegistry(StaffToolsPlugin plugin) {
    this.plugin = plugin;
    plugin.getLogger().warning("Event Registry lacks implementation details.");
  }

  public void registerEvents() {}
}
