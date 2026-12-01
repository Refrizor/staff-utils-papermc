package me.refrizor.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.refrizor.help.HelpItem;
import me.refrizor.help.HelpMenuBuilder;

import java.time.ZoneId;
import java.time.DateTimeException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.LiteralMessage;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

public class CommandTimeUtils extends AbstractBrigadierCommand {
  private static final ZoneId utcZone = ZoneOffset.UTC;
  private static final List<HelpItem> helpItems =
      List.of(
          new HelpItem("help", "Displays the help menu."),
          new HelpItem("now", "Displays the current time in UTC."),
          new HelpItem("now <timezone>", "Displays the current time in the specified timezone."));

  public CommandTimeUtils() {
    super("timeutils");
  }

  private static ZonedDateTime getDateTimeNow(ZoneId zoneId) {
    return ZonedDateTime.now(zoneId);
  }

  @Override
  public LiteralCommandNode<CommandSourceStack> createCommand() {
    return Commands.literal(this.getCommandName())
        .executes(
            ctx -> {
              new HelpMenuBuilder("Time Utils Help", helpItems)
                  .buildHelpMenu()
                  .send(ctx.getSource());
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
                              ZoneId zone;
                              try {
                                zone = ZoneId.of(input);
                              } catch (DateTimeException e) {
                                throw new SimpleCommandExceptionType(
                                    new LiteralMessage("Unknown timezone: " + input)).create();
                              }
                              ZonedDateTime now = getDateTimeNow(zone);

                              ctx.getSource()
                                  .getSender()
                                  .sendRichMessage("Current time in " + zone + ": " + now);
                              return 1;
                            })))
        .build();
  }
}
