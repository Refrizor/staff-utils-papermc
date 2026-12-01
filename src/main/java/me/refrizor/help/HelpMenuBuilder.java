package me.refrizor.help;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class HelpMenuBuilder {
  private final String title;
  private final List<HelpItem> helpItemList;
  private final List<MenuRestriction> restrictions;
  private Component helpComponent;

  public HelpMenuBuilder(@Nullable String title) {
    this.title = title == null ? "Help Menu" : title;
    this.helpItemList = new ArrayList<>();
    this.restrictions = new ArrayList<>();
  }

  public HelpMenuBuilder(
      @Nullable String title, List<HelpItem> helpItemList, MenuRestriction... restrictions) {
    this.title = title == null ? "Help Menu" : title;
    this.helpItemList = helpItemList == null ? new ArrayList<>() : helpItemList;
    this.restrictions = new ArrayList<>(List.of(restrictions));
  }

  public HelpMenuBuilder buildHelpMenu() {

    helpComponent = Component.empty().append(Component.newline());
    helpComponent =
        helpComponent
            .append(Component.text(this.title + ":", NamedTextColor.GOLD))
            .append(Component.newline());

    Component helpItemPrefix = Component.text("- ", NamedTextColor.GRAY);

    for (HelpItem helpItem : helpItemList) {
      helpComponent =
          helpComponent
              .append(helpItemPrefix)
              .append(Component.text(helpItem.getArgLabel(), NamedTextColor.YELLOW))
              .append(
                  Component.text(": " + helpItem.getDescription() + "\n", NamedTextColor.WHITE));
    }
    return this;
  }

  public HelpMenuBuilder addHelpItem(HelpItem helpItem) {
    this.helpItemList.add(helpItem);
    return this;
  }

  public HelpMenuBuilder addRestriction(MenuRestriction restriction) {
    this.restrictions.add(restriction);
    return this;
  }

  public HelpMenuBuilder removeRestriction(MenuRestriction restriction) {
    this.restrictions.remove(restriction);
    return this;
  }

  public void send(@NotNull CommandSourceStack source) {
    if (helpComponent == null) {
      throw new IllegalStateException("helpMenuComponent is null");
    }

    if (hasRestriction(MenuRestriction.REQUIRE_PLAYER)) {
      if (!(source.getSender() instanceof Player)) {
        source
            .getSender()
            .sendMessage(Component.text("You must be a player to execute this command."));
      }
      return;
    }

    source.getSender().sendMessage(helpComponent);
  }

  private boolean hasRestriction(MenuRestriction restriction) {
    return this.restrictions.contains(restriction);
  }

  public enum MenuRestriction {
    REQUIRE_PLAYER,
    TEST
  }
}
