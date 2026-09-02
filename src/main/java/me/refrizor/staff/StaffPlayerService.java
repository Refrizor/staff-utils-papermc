package me.refrizor.staff;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class StaffPlayerService {
  private final StaffPlayerRepository repository;

  public StaffPlayerService(StaffPlayerRepository repository) {
    this.repository = repository;
  }

  public CompletableFuture<StaffPlayer> getStaffPlayer(UUID uuid) {
    return repository.getStaffPlayer(uuid);
  }

  public CompletableFuture<List<StaffPlayer>> getAllStaffPlayers() {
    return repository.getAllStaff();
  }
}
