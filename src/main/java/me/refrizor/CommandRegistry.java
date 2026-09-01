package me.refrizor;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.commands.CommandFly;
import me.refrizor.commands.CommandTimeUtils;

public class CommandRegistry {
  private final StaffToolsPlugin plugin;

  public CommandRegistry(StaffToolsPlugin plugin) {
    this.plugin = plugin;
  }

  public void registerCommands(Commands commands) {
    // Simple commands
    registerIfEnabled(commands, "fly", "fly", new CommandFly(plugin));

    // Brigadier commands
    registerIfEnabled(commands, "timeutils", CommandTimeUtils.createCommand("timeutils"));
  }

  /*
  Register commands if enabled in configuration.
   */
  private void registerIfEnabled(
      Commands registrar, String configName, LiteralCommandNode<CommandSourceStack> command) {
    if (!plugin.getConfig().getBoolean("commands." + configName + ".enabled", true)) {
      return;
    }

    registrar.register(command);
  }

  private void registerIfEnabled(
          Commands registrar, String configName, String label, final BasicCommand command) {
    if (!plugin.getConfig().getBoolean("commands." + configName + ".enabled", true)) {
      return;
    }

    registrar.register(label, command);
  }
}
