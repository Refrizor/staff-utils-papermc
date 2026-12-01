package me.refrizor.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.bootstrap.DIContainer;
import me.refrizor.db.audit.CommandAuditor;
import me.refrizor.db.audit.AuditRecorder;
import me.refrizor.db.audit.AuditedBasicCommand;
import me.refrizor.StaffToolsPlugin;

public class CommandRegistry {
  private final StaffToolsPlugin plugin;
  private final DIContainer diContainer;
  private final CommandAuditor auditor;

  public CommandRegistry(StaffToolsPlugin plugin, DIContainer diContainer) {
    this.plugin = plugin;
    this.diContainer = diContainer;
    this.auditor = new CommandAuditor(new AuditRecorder(diContainer.getAuditLogRepository()), plugin.getLogger());
  }

  public void registerCommands(Commands commands) {
    // Simple commands
    registerIfEnabled(commands, "fly", "fly", new CommandFly());

    // Brigadier commands
    registerIfEnabled(commands, "timeutils", new CommandTimeUtils().createCommand());
    registerIfEnabled(
        commands,
        "staffutils",
        new CommandStaffUtils(
                diContainer.getDatabaseManager(),
                diContainer.getStaffPlayerService(),
                diContainer.getAuditLogRepository(),
                plugin.getLogger())
            .createCommand());
    registerIfEnabled(
        commands,
        "staff",
        new CommandStaff(plugin, diContainer.getStaffPlayerService()).createCommand());
  }

  /*
  Register commands if enabled in configuration.
   */
  private void registerIfEnabled(
      Commands registrar, String configName, final LiteralCommandNode<CommandSourceStack> command) {
    if (!plugin.getConfig().getBoolean("commands." + configName + ".enabled", true)) {
      return;
    }

    registrar.register((LiteralCommandNode<CommandSourceStack>) auditor.wrap(command));
  }

  private void registerIfEnabled(
      Commands registrar, String configName, String label, final BasicCommand command) {
    if (!plugin.getConfig().getBoolean("commands." + configName + ".enabled", true)) {
      return;
    }

    registrar.register(label, new AuditedBasicCommand(label, command, auditor));
  }
}
