package me.refrizor.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.db.DatabaseManager;
import me.refrizor.help.HelpItem;
import me.refrizor.help.HelpMenuBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.sql.Connection;
import java.sql.SQLException;

import static me.refrizor.db.DatabaseManager.CONNECTION_ESTABLISHED_TEXT;

public class CommandStaffUtils {
  private final DatabaseManager databaseManager;

  public CommandStaffUtils(DatabaseManager databaseManager) {
    this.databaseManager = databaseManager;
  }

  public LiteralCommandNode<CommandSourceStack> createCommand(final String commandName) {
    return Commands.literal(commandName)
        .executes(
            ctx -> {
              HelpMenuBuilder menuBuilder =
                  new HelpMenuBuilder("Staff Utils Help")
                      .addHelpItem(new HelpItem("help", "Show the help menu."))
                      .addHelpItem(new HelpItem("db", "Test database connection."))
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
        .build();
  }
}
