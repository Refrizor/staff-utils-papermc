package me.refrizor.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.db.DatabaseManager;
import me.refrizor.db.audit.AuditEntry;
import me.refrizor.db.audit.AuditLogRepository;
import me.refrizor.help.HelpItem;
import me.refrizor.help.HelpMenuBuilder;
import me.refrizor.staff.StaffPlayer;
import me.refrizor.staff.StaffPlayerService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static me.refrizor.db.DatabaseManager.CONNECTION_ESTABLISHED_TEXT;

public class CommandStaffUtils extends AbstractBrigadierCommand {
  private final DatabaseManager databaseManager;
  private final StaffPlayerService staffPlayerService;
  private final AuditLogRepository auditLogRepository;

  public CommandStaffUtils(
      DatabaseManager databaseManager,
      StaffPlayerService staffPlayerService,
      AuditLogRepository auditLogRepository) {
    super("staffutils");
    this.databaseManager = databaseManager;
    this.staffPlayerService = staffPlayerService;
    this.auditLogRepository = auditLogRepository;
  }

  @Override
  public LiteralCommandNode<CommandSourceStack> createCommand() {
    return Commands.literal(this.getCommandName())
        .executes(
            ctx -> {
              HelpMenuBuilder menuBuilder =
                  new HelpMenuBuilder("Staff Utils Help")
                      .addHelpItem(new HelpItem("help", "Show the help menu."))
                      .addHelpItem(new HelpItem("db", "Test database connection."))
                      .addHelpItem(new HelpItem("logs", "Test view audit logs."))
                      .buildHelpMenu();
              menuBuilder.send(ctx.getSource());
              return 1;
            })
        .then(
            Commands.literal("db")
                .executes(
                    ctx -> {
                      try (Connection connection = this.databaseManager.getConnection()) {
                        Component successComp =
                            Component.text(
                                "%s %s (%s)"
                                    .formatted(
                                        CONNECTION_ESTABLISHED_TEXT,
                                        connection.getMetaData().getDriverName(),
                                        connection.getMetaData().getDriverVersion()),
                                NamedTextColor.GREEN);

                        ctx.getSource().getSender().sendMessage(successComp);
                        return 1;
                      } catch (SQLException e) {
                        Component failComp =
                            Component.text(
                                "%s Error: %s"
                                    .formatted(CONNECTION_ESTABLISHED_TEXT, e.getMessage()),
                                NamedTextColor.RED);
                        ctx.getSource().getSender().sendMessage(failComp);
                        throw new RuntimeException(e);
                      }
                    })
                .requires(
                    sourceStack -> sourceStack.getSender().hasPermission("stafftools.db.test")))
        .then(
            Commands.literal("logs")
                .executes(
                    ctx -> {
                      CommandSender sender = ctx.getSource().getSender();

                      this.auditLogRepository
                          .getAuditLogs()
                          .whenComplete(
                              (auditEntries, throwable) -> {
                                if (auditEntries == null || auditEntries.isEmpty()) {
                                  sender.sendMessage(Component.text("No audit logs recorded yet."));
                                  return;
                                }
                                buildAuditLogs(auditEntries)
                                    .whenComplete(
                                        (component, throwable1) -> {
                                          if (throwable1 != null) {
                                            sender.sendMessage(component);
                                          }
                                        });
                              });
                      return 1;
                    }))
        .build();
  }

  private CompletableFuture<Component> buildAuditLogs(List<AuditEntry> auditEntries) {
    List<CompletableFuture<TextComponent>> entryComponents =
        auditEntries.stream()
            .map(
                entry ->
                    staffPlayerService
                        .getStaffPlayer(entry.getSubjectActorId())
                        .thenApply(
                            staffPlayer ->
                                Component.text(
                                    staffPlayer
                                        .map(StaffPlayer::mojangUsername)
                                        .orElse("Unknown Player"))))
            .toList();

    CompletableFuture<Void> all =
        CompletableFuture.allOf(entryComponents.toArray(CompletableFuture[]::new));

    return all.thenApply(
        ignored -> {
          Component component =
              Component.newline()
                  .append(
                      Component.text("Audit Logs", NamedTextColor.AQUA, TextDecoration.UNDERLINED)
                          .appendNewline());

          for (CompletableFuture<TextComponent> entryComponent : entryComponents) {
            component = component.append(entryComponent.join()).appendNewline();
          }

          return component;
        });
  }
}
