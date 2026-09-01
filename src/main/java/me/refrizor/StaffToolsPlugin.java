package me.refrizor;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

public class StaffToolsPlugin extends JavaPlugin {
  private CommandRegistry commandRegistry;

  @Override
  public void onEnable() {
    super.onEnable();

    commandRegistry = new CommandRegistry(this);
    getLifecycleManager()
        .registerEventHandler(
            LifecycleEvents.COMMANDS, event -> commandRegistry.registerCommands(event.registrar()));
  }

  @Override
  public void onDisable() {
    super.onDisable();
  }
}
