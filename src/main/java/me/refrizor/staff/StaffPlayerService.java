package me.refrizor.staff;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

public class StaffPlayerService {
  private final StaffPlayerRepository repository;

  public StaffPlayerService(StaffPlayerRepository repository) {
    this.repository = repository;
  }

  public StaffPlayer getStaffPlayer(UUID uuid) {
    try {
      return repository.getStaffPlayer(uuid).get();
    } catch (ExecutionException | InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  public List<StaffPlayer> getAllStaffPlayers() {
    try {
      return repository.getAllStaff().get();
    } catch (ExecutionException | InterruptedException e) {
      throw new RuntimeException(e);
    }
  }
}
