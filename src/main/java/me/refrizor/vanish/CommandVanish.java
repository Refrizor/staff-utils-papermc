package me.refrizor.vanish;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.refrizor.StaffToolsPlugin;
import me.refrizor.db.audit.AuditRecorder;
import me.refrizor.db.audit.AuditRequest;
import me.refrizor.db.audit.AuditResult;
import me.refrizor.messages.MessageKey;
import me.refrizor.messages.MessageService;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.logging.Level;

/**
 * State-only command. Visibility is intentionally deferred to the NMS integration, which TODO lol
 */
public final class CommandVanish implements BasicCommand {
  private final StaffToolsPlugin plugin;
  private final VanishService service;
  private final AuditRecorder auditRecorder;
  private final MessageService messages;

  public CommandVanish(
      StaffToolsPlugin plugin, VanishService service, AuditRecorder auditRecorder,
      MessageService messages) {
    this.plugin = plugin;
    this.service = service;
    this.auditRecorder = auditRecorder;
    this.messages = messages;
  }

  @Override
  public String permission() {
    return "stafftools.vanish";
  }

  @Override
  public void execute(CommandSourceStack source, String[] args) {
    if (!(source.getSender() instanceof Player player)) {
      messages.send(source.getSender(), MessageKey.PLAYER_ONLY);
      throw new IllegalArgumentException("This command requires a player");
    }
    if (args.length != 0) {
      messages.send(player, MessageKey.VANISH_USAGE);
      throw new IllegalArgumentException("Unexpected vanish arguments");
    }

    UUID playerId = player.getUniqueId();
    String playerName = player.getName();
    String worldName = player.getWorld().getName();

    service
        .toggle(playerId)
        .whenComplete(
            (transition, error) -> {
              AuditResult result;
              String reason;
              MessageKey message;
              if (error != null) {
                plugin
                    .getLogger()
                    .log(Level.WARNING, "Failed to toggle vanish state for " + playerId, error);
                result = AuditResult.FAILED;
                reason = error.getClass().getSimpleName();
                message = MessageKey.VANISH_ERROR;
              } else {
                result =
                    transition == VanishService.Transition.NOT_REGISTERED
                        ? AuditResult.DENIED
                        : AuditResult.SUCCEEDED;
                reason = transition.name();
                message =
                    switch (transition) {
                      case VANISHED, ALREADY_VANISHED -> MessageKey.VANISH_ENABLED;
                      case UNVANISHED, ALREADY_VISIBLE -> MessageKey.VANISH_DISABLED;
                      case NOT_REGISTERED -> MessageKey.VANISH_NOT_REGISTERED;
                    };
              }

              recordCompletion(playerId, playerName, worldName, result, reason);
              if (plugin.isEnabled()) {
                plugin
                    .getServer()
                    .getScheduler()
                    .runTask(
                        plugin,
                        () -> {
                          Player online = plugin.getServer().getPlayer(playerId);
                          if (online != null) {
                            messages.send(online, message);
                          }
                        });
              }
            });
  }

  // The registry audits dispatch; this separate action records the actual async outcome.
  private void recordCompletion(
      UUID playerId, String playerName, String worldName, AuditResult result, String reason) {
    try {
      auditRecorder
          .record(new AuditRequest(playerId, "vanish state", worldName, result, reason, playerName))
          .whenComplete(
              (entry, error) -> {
                if (error != null) {
                  plugin
                      .getLogger()
                      .log(Level.WARNING, "Unable to persist vanish completion audit", error);
                }
              });
    } catch (RuntimeException e) {
      plugin.getLogger().log(Level.WARNING, "Unable to queue vanish completion audit", e);
    }
  }
}
