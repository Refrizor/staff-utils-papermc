package me.refrizor.vanish;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

/** Applies persistent vanish state through Paper's plugin-scoped visibility API. */
public final class VanishVisibility implements Listener {
  private final Plugin plugin;
  private final VanishService service;

  public VanishVisibility(Plugin plugin, VanishService service) {
    this.plugin = plugin;
    this.service = service;
  }

  @EventHandler(priority = EventPriority.HIGHEST)
  public void onJoin(PlayerJoinEvent event) {
    refresh(event.getPlayer());
  }

  /** Refresh both directions: changing vanish also changes who this viewer may see. */
  public void refresh(Player changed) {
    for (Player other : plugin.getServer().getOnlinePlayers()) {
      if (other.getUniqueId().equals(changed.getUniqueId())) continue;
      apply(other, changed);
      apply(changed, other);
    }
  }

  public void refreshAll() {
    for (Player player : plugin.getServer().getOnlinePlayers()) refresh(player);
  }

  public void restoreAll() {
    for (Player viewer : plugin.getServer().getOnlinePlayers()) {
      for (Player target : plugin.getServer().getOnlinePlayers()) {
        if (!viewer.getUniqueId().equals(target.getUniqueId())) {
          viewer.showPlayer(plugin, target);
        }
      }
    }
  }

  private void apply(Player viewer, Player target) {
    boolean canSeeVanished = service.isVanished(viewer.getUniqueId())
        && viewer.hasPermission("stafftools.vanish");
    if (service.isVanished(target.getUniqueId()) && !canSeeVanished) {
      viewer.hidePlayer(plugin, target);
    } else {
      viewer.showPlayer(plugin, target);
    }
  }
}
