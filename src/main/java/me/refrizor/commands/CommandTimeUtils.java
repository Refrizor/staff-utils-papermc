package me.refrizor.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.help.HelpItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

public class CommandTimeUtils {
  private static final ZoneId utcZone = ZoneOffset.UTC;
  private static final List<HelpItem> helpItems =
      List.of(
          new HelpItem("help", "Displays the help menu."),
          new HelpItem("now", "Displays the current time in UTC."),
          new HelpItem("now <timezone>", "Displays the current time in the specified timezone."));

  public static LiteralCommandNode<CommandSourceStack> createCommand(final String commandName) {
    return Commands.literal(commandName)
        .executes(
            ctx -> {
              sendHelpMenu(ctx.getSource());
              return 1;
            })
        .then(
            Commands.literal("now")
                .executes(
                    ctx -> {
                      ctx.getSource()
                          .getSender()
                          .sendRichMessage("Current time: " + getDateTimeNow(utcZone));
                      return 1;
                    })
                .then(
                    Commands.argument("timezone", StringArgumentType.word())
                        .executes(
                            ctx -> {
                              String input = StringArgumentType.getString(ctx, "timezone");
                              ZoneId zone = ZoneId.of(input);
                              ZonedDateTime now = getDateTimeNow(zone);

                              ctx.getSource()
                                  .getSender()
                                  .sendRichMessage("Current time in " + zone + ": " + now);
                              return 1;
                            })))
        .build();
  }

  private static void sendHelpMenu(CommandSourceStack sourceStack) {
    Component baseComp = Component.empty().append(Component.newline());
    Component helpItemPrefix = Component.text("- ", NamedTextColor.GRAY);
    baseComp = baseComp.append(Component.text("TimeUtils Help Menu:\n", NamedTextColor.GOLD));

    for (HelpItem helpItem : helpItems) {
      baseComp =
          baseComp
              .append(helpItemPrefix)
              .append(Component.text(helpItem.getArgLabel(), NamedTextColor.YELLOW))
              .append(
                  Component.text(": " + helpItem.getDescription() + "\n", NamedTextColor.WHITE));
    }

    sourceStack.getSender().sendMessage(baseComp);
  }

  private static ZonedDateTime getDateTimeNow(ZoneId zoneId) {
    return ZonedDateTime.now(zoneId);
  }


}
