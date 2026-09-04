package me.refrizor.commands;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.jetbrains.annotations.NotNull;

public abstract class AbstractBrigadierCommand {
  private final String commandName;

  public AbstractBrigadierCommand(@NotNull final String commandName) {
    this.commandName = commandName;
  }

  abstract LiteralCommandNode<CommandSourceStack> createCommand();

  public String getCommandName() {
    return commandName;
  }
}
