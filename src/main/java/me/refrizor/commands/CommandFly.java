package me.refrizor.commands;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.refrizor.StaffToolsPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

public class CommandFly implements BasicCommand {
    private final StaffToolsPlugin plugin;
    public CommandFly(StaffToolsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @Nullable String permission() {
        return "stafftools.fly";
    }

    @Override
    public void execute(CommandSourceStack source, String[] strings) {
        if(!(source.getSender() instanceof Player)){
            source.getSender().sendRichMessage("You must be a player to execute this command.");
            return;
        }
        Player player = (Player) source.getSender();

        if(!player.getAllowFlight()){
            player.setAllowFlight(true);
            player.sendMessage(Component.text("Flight has been enabled."));
        }else{
            player.setAllowFlight(false);
            player.sendMessage(Component.text("Flight has been disabled."));
        }
    }
}
