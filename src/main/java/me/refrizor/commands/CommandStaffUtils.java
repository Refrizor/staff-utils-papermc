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
import me.refrizor.utils.TimeFormatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

public class CommandStaffUtils extends AbstractBrigadierCommand {
  private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
  private final DatabaseManager databaseManager;
  private final StaffPlayerService staffPlayerService;
  private final AuditLogRepository auditLogRepository;
  private final Logger logger;

  public CommandStaffUtils(
      DatabaseManager databaseManager,
      StaffPlayerService staffPlayerService,
      AuditLogRepository auditLogRepository,
      Logger logger) {
    super("staffutils");
    this.databaseManager = databaseManager;
    this.staffPlayerService = staffPlayerService;
    this.auditLogRepository = auditLogRepository;
    this.logger = logger;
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
                                        DatabaseManager.CONNECTION_ESTABLISHED_TEXT,
                                        connection.getMetaData().getDriverName(),
                                        connection.getMetaData().getDriverVersion()),
                                NamedTextColor.GREEN);

                        ctx.getSource().getSender().sendMessage(successComp);
                        return 1;
                      } catch (SQLException e) {
                        Component failComp =
                            Component.text(
                                "%s Error: %s"
                                    .formatted(DatabaseManager.CONNECTION_FAILED_TEXT, e.getMessage()),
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
                              (auditEntries, _) -> {
                                if (auditEntries.isEmpty()) {
                                  sender.sendMessage(Component.text("No audit logs recorded yet."));
                                  return;
                                }
                                buildAuditLogs(auditEntries)
                                    .whenComplete(
                                        (component, _) -> {
                                          sender.sendMessage(component);
                                        });
                              })
                          .exceptionally(
                              throwable -> {
                                sender.sendMessage(
                                    Component.text(
                                        "Error on retrieving logs: " + throwable.getMessage(),
                                        NamedTextColor.RED));
                                throwable.printStackTrace();
                                return null;
                              });
                      return 1;
                    }))
        .build();
  }

  private CompletableFuture<Component> buildAuditLogs(List<AuditEntry> auditEntries) {
    List<CompletableFuture<Component>> resolvedEntries =
        auditEntries.stream().map(this::buildAuditLogEntry).toList();

    return CompletableFuture.allOf(resolvedEntries.toArray(CompletableFuture[]::new))
        .thenApply(
            ignored -> {
              TextComponent.Builder component = Component.text();

              component
                  .append(
                      MINI_MESSAGE.deserialize("<aqua><underlined>Audit Logs</underlined></aqua>"))
                  .appendNewline();

              for (CompletableFuture<Component> resolvedEntry : resolvedEntries) {
                component.append(resolvedEntry.join()).appendNewline();
              }

              return component.build();
            });
  }

  private CompletableFuture<Component> buildAuditLogEntry(AuditEntry entry) {
    return staffPlayerService
        .getStaffPlayer(entry.getSubjectActorId())
        .thenApply(
            staffPlayer -> {
              String username =
                  staffPlayer.map(StaffPlayer::mojangUsername).orElse("Unknown Player");

              long timestamp = Long.parseLong(entry.getCreatedAtMs());

              Component tooltip =
                  MINI_MESSAGE.deserialize(
                      """
              <gray>ID:</gray> <white><id></white>
              <gray>Action:</gray> <white><action></white>
              <gray>Result:</gray> <white><result></white>
              <gray>World:</gray> <white><world></white>
              <gray>Reason:</gray> <white><reason></white>
              <gray>Metadata:</gray> <white><metadata></white>
              """,
                      Placeholder.unparsed("id", entry.getId().toString()),
                      Placeholder.unparsed("action", entry.getAction()),
                      Placeholder.unparsed("result", entry.getResult()),
                      Placeholder.unparsed(
                          "world", entry.getWorldName() != null ? entry.getWorldName() : "N/A"),
                      Placeholder.unparsed(
                          "reason", entry.getReason() != null ? entry.getReason() : "N/A"),
                      Placeholder.unparsed(
                          "metadata", entry.getMetadata() != null ? entry.getMetadata() : "N/A"));

              return MINI_MESSAGE
                  .deserialize(
                      "<gray>[<date>] [<time>]</gray> <white><username></white>: <action>",
                      Placeholder.unparsed(
                          "date",
                          TimeFormatter.formatUnixTimestamp(timestamp, TimeFormatter.ISO_DATE)),
                      Placeholder.unparsed(
                          "time", TimeFormatter.formatUnixTimestamp(timestamp, TimeFormatter.TIME)),
                      Placeholder.unparsed("username", username),
                      Placeholder.unparsed("action", entry.getAction()))
                  .hoverEvent(HoverEvent.showText(tooltip));
            });
  }
}
