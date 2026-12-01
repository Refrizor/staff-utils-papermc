package me.refrizor.player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class StaffPlayerService {
  private final StaffPlayerRepository repository;
  private final StaffPlayerCache cache;

  public StaffPlayerService(StaffPlayerRepository repository, StaffPlayerCache cache) {
    this.repository = repository;
    this.cache = cache;
  }

  public CompletableFuture<Optional<StaffPlayer>> getStaffPlayer(UUID uuid) {
    StaffPlayer cached = cache.get(uuid);
    if (cached != null) {
      return CompletableFuture.completedFuture(Optional.of(cached));
    }
    return repository
        .getStaffPlayer(uuid)
        .thenApply(
            staffPlayer -> {
              staffPlayer.ifPresent(cache::put);
              return staffPlayer;
            });
  }

  public CompletableFuture<List<StaffPlayer>> getAllStaffPlayers() {
    return repository.getAllStaff();
  }
}
