package me.refrizor.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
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

public class CommandStaff {
  private static final List<HelpItem> helpItems =
      List.of(
          new HelpItem("help", "Displays the help menu."),
          new HelpItem("list", "List all staff members."),
          new HelpItem("add", "Add a staff member."),
          new HelpItem("remove", "Remove a staff member."));
  private final StaffPlayerService service;

  public CommandStaff(StaffPlayerService service) {
    this.service = service;
  }

  public LiteralCommandNode<CommandSourceStack> createCommand(final String commandName) {
    return Commands.literal(commandName)
        .executes(
            ctx -> {
              new HelpMenuBuilder("Staff Help", helpItems).buildHelpMenu().send(ctx.getSource());
              return 1;
            })
        .then(
            Commands.literal("list")
                .executes(
                    ctx -> {
                      List<StaffPlayer> staffPlayers = this.service.getAllStaffPlayers();
                      ctx.getSource().getSender().sendMessage(buildStaffList(staffPlayers));
                      return 1;
                    }))
        .build();
  }

  private Component buildStaffList(List<StaffPlayer> staffPlayers) {
    List<Component> components = new ArrayList<>();
    for (StaffPlayer staffPlayer : staffPlayers) {
      String createdAt = UnixUtils.formatUnixTimestamp(staffPlayer.getAddedAtMs(), UnixUtils.TimeFormatKind.MONTH_DAY_YEAR_HOUR_MINUTE);
      components.add(
          Component.text(
              String.format(
                  "%s - Role: %s - Added on: %s",
                  staffPlayer.getMojangUsername(), staffPlayer.getRole(), createdAt)));
    }
    return Component.newline()
        .append(Component.text("Staff List", NamedTextColor.GRAY, TextDecoration.UNDERLINED))
        .appendNewline()
        .append(Component.join(JoinConfiguration.separator(Component.newline()), components));
  }
}
