package me.refrizor.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.refrizor.messages.MessageKey;
import me.refrizor.messages.MessageService;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

public class CommandFly implements BasicCommand {
  private final MessageService messages;

  public CommandFly(MessageService messages) {
    this.messages = messages;
  }

  @Override
  public @Nullable String permission() {
    return "stafftools.fly";
  }

  @Override
  public void execute(CommandSourceStack source, String[] args) {
    if (!(source.getSender() instanceof Player player)) {
      messages.send(source.getSender(), MessageKey.PLAYER_ONLY);
      throw new IllegalArgumentException("This command requires a player");
    }

    boolean enabled = !player.getAllowFlight();
    player.setAllowFlight(enabled);
    messages.send(player, enabled ? MessageKey.FLIGHT_ENABLED : MessageKey.FLIGHT_DISABLED);
  }
}
