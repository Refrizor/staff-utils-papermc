package me.refrizor.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

public class CommandFly implements BasicCommand {


    @Override
    public @Nullable String permission() {
        return "stafftools.fly";
    }

    @Override
    public void execute(CommandSourceStack source, String[] strings) {
        if(!(source.getSender() instanceof Player player)){
            source.getSender().sendRichMessage("You must be a player to execute this command.");
            throw new IllegalArgumentException("This command requires a player");
        }

      if(!player.getAllowFlight()){
            player.setAllowFlight(true);
            player.sendMessage(Component.text("Flight has been enabled."));
        }else{
            player.setAllowFlight(false);
            player.sendMessage(Component.text("Flight has been disabled."));
        }
    }
}
