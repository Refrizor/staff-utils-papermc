package me.refrizor.player;

import me.refrizor.cache.SimpleCache;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;

public class StaffPlayerCache implements SimpleCache<StaffPlayer, UUID> {
  private final Map<UUID, StaffPlayer> cache = new ConcurrentHashMap<>();

  @Override
  public StaffPlayer get(UUID id) {
    return cache.get(id);
  }

  @Override
  public boolean contains(UUID value) {
    return cache.containsKey(value);
  }

  @Override
  public void put(StaffPlayer player) {
    cache.put(player.mojangId(), player);
  }

  @Override
  public void remove(UUID id) {
    cache.remove(id);
  }

  @Override
  public void clear() {
    cache.clear();
  }
}
