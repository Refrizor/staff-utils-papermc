package me.refrizor.vanish;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

class VanishVisibilityTest {
  @Test
  void joinAndTransitionsRefreshBothDirectionsWithPermissionChecks() {
    Plugin plugin = mock(Plugin.class);
    Server server = mock(Server.class);
    VanishService service = mock(VanishService.class);
    Player staff = player();
    Player viewer = player();
    when(plugin.getServer()).thenReturn(server);
    doReturn(List.of(staff, viewer)).when(server).getOnlinePlayers();
    when(service.isVanished(staff.getUniqueId())).thenReturn(true);
    var visibility = new VanishVisibility(plugin, service);

    visibility.onJoin(new PlayerJoinEvent(viewer, (net.kyori.adventure.text.Component) null));
    verify(viewer).hidePlayer(plugin, staff);
    verify(staff).showPlayer(plugin, viewer);

    when(service.isVanished(viewer.getUniqueId())).thenReturn(true);
    visibility.refresh(viewer);
    verify(viewer, times(2)).hidePlayer(plugin, staff);

    when(viewer.hasPermission("stafftools.vanish")).thenReturn(true);
    when(staff.hasPermission("stafftools.vanish")).thenReturn(true);
    visibility.refresh(viewer);
    verify(viewer).showPlayer(plugin, staff);
    verify(staff, times(2)).showPlayer(plugin, viewer);

    when(service.isVanished(viewer.getUniqueId())).thenReturn(false);
    visibility.refresh(viewer);
    verify(viewer, times(3)).hidePlayer(plugin, staff);
    verify(staff, times(3)).showPlayer(plugin, viewer);

    when(service.isVanished(staff.getUniqueId())).thenReturn(false);
    visibility.refresh(staff);
    verify(viewer, times(2)).showPlayer(plugin, staff);
    visibility.restoreAll();
    verify(viewer, times(3)).showPlayer(plugin, staff);
    verify(viewer, never()).hidePlayer(plugin, viewer);
  }

  private Player player() {
    Player player = mock(Player.class);
    when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    return player;
  }
}
