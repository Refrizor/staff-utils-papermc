package me.refrizor.staff;

import me.refrizor.cache.SimpleCache;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StaffPlayerCache implements SimpleCache<StaffPlayer, UUID> {
  private final Map<UUID, StaffPlayer> cache = new HashMap<>();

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
    cache.put(player.getMojangId(), player);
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
