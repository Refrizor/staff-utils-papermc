package me.refrizor.help;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.List;

public class HelpMenu {
  private Component buildHelpMenu(List<HelpItem> helpItems) {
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

    return baseComp;
  }
}
