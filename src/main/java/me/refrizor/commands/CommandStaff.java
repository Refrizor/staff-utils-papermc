package me.refrizor.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.StaffToolsPlugin;
import me.refrizor.help.HelpItem;
import me.refrizor.help.HelpMenuBuilder;
import me.refrizor.staff.StaffPlayer;
import me.refrizor.staff.StaffPlayerService;
import me.refrizor.utils.UnixUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;

public class CommandStaff extends AbstractBrigadierCommand {
  private static final List<HelpItem> helpItems =
      List.of(
          new HelpItem("help", "Displays the help menu."),
          new HelpItem("list", "List all staff members."),
          new HelpItem("add", "Add a staff member."),
          new HelpItem("remove", "Remove a staff member."));
  private final StaffToolsPlugin plugin;
  private final StaffPlayerService service;

  public CommandStaff(StaffToolsPlugin plugin, StaffPlayerService service) {
    super("staff");
    this.plugin = plugin;
    this.service = service;
  }

  @Override
  public LiteralCommandNode<CommandSourceStack> createCommand() {
    return Commands.literal(this.getCommandName())
        .executes(
            ctx -> {
              new HelpMenuBuilder("Staff Help", helpItems).buildHelpMenu().send(ctx.getSource());
              return 1;
            })
        .then(
            Commands.literal("list")
                .executes(
                    ctx -> {
                      var sender = ctx.getSource().getSender();
                      this.service
                          .getAllStaffPlayers()
                          .whenComplete(
                              (staffPlayers, error) ->
                                  plugin
                                      .getServer()
                                      .getScheduler()
                                      .runTask(
                                          plugin,
                                          () -> {
                                            if (error != null) {
                                              plugin
                                                  .getLogger()
                                                  .warning(
                                                      "Failed to load staff players: "
                                                          + error.getMessage());
                                              sender.sendMessage(
                                                  Component.text(
                                                      "Unable to load the staff list right now.",
                                                      NamedTextColor.RED));
                                              return;
                                            }

                                            sender.sendMessage(buildStaffList(staffPlayers));
                                          }));
                      return 1;
                    }))
        .build();
  }

  private Component buildStaffList(List<StaffPlayer> staffPlayers) {
    List<Component> components = new ArrayList<>();
    for (StaffPlayer staffPlayer : staffPlayers) {
      String createdAt =
          UnixUtils.formatUnixTimestamp(
              staffPlayer.addedAtMs(), UnixUtils.TimeFormatKind.MONTH_DAY_YEAR_HOUR_MINUTE);
      components.add(
          Component.text(
              String.format(
                  "%s - Role: %s - Added on: %s",
                  staffPlayer.mojangUsername(), staffPlayer.role(), createdAt)));
    }
    return Component.newline()
        .append(Component.text("Staff List", NamedTextColor.GRAY, TextDecoration.UNDERLINED))
        .appendNewline()
        .append(Component.join(JoinConfiguration.separator(Component.newline()), components));
  }
}
