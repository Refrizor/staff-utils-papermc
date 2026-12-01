package me.refrizor.vanish;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

/**
 * Owns persistent vanish state.
 * All mutations are serialized on the database executor.
 */
public final class VanishService {
  private final VanishedPlayerRepository repository;
  private final Consumer<UUID> stateChanged;
  private final ConcurrentHashMap<UUID, VanishedPlayerRecord> vanishedPlayers =
      new ConcurrentHashMap<>();
  /** Load all state after migrations, before publishing this service to commands or listeners. */
  public VanishService(VanishedPlayerRepository repository) throws SQLException {
    this(repository, playerId -> {});
  }

  public VanishService(VanishedPlayerRepository repository, Consumer<UUID> stateChanged)
      throws SQLException {
    this.repository = Objects.requireNonNull(repository);
    this.stateChanged = Objects.requireNonNull(stateChanged);
    for (VanishedPlayerRecord record : repository.findAll()) {
      vanishedPlayers.put(record.playerId(), record);
    }
  }

  public boolean isVanished(UUID playerId) {
    return vanishedPlayers.containsKey(playerId);
  }

  public Optional<VanishedPlayerRecord> find(UUID playerId) {
    return Optional.ofNullable(vanishedPlayers.get(playerId));
  }

  public List<VanishedPlayerRecord> getVanishedPlayers() {
    return List.copyOf(vanishedPlayers.values());
  }

  public CompletableFuture<Transition> toggle(UUID playerId) {
    Objects.requireNonNull(playerId);
    return submit(() -> transition(playerId, !isVanished(playerId), 0L));
  }

  public CompletableFuture<Transition> vanish(UUID playerId, long flags) {
    Objects.requireNonNull(playerId);
    return submit(() -> transition(playerId, true, flags));
  }

  public CompletableFuture<Transition> unvanish(UUID playerId) {
    Objects.requireNonNull(playerId);
    return submit(() -> transition(playerId, false, 0L));
  }

  /** Flags are an opaque bitmask for now; implementation will come later! */
  public CompletableFuture<Boolean> setFlags(UUID playerId, long flags) {
    Objects.requireNonNull(playerId);
    return submit(() -> {
      VanishedPlayerRecord current = vanishedPlayers.get(playerId);
      if (current == null) {
        return false;
      }
      repository.updateFlags(playerId, flags);
      vanishedPlayers.put(playerId,
          new VanishedPlayerRecord(playerId, flags, current.createdAtMs()));
      return true;
    });
  }

  private Transition transition(UUID playerId, boolean enable, long flags) throws SQLException {
    if (enable) {
      if (isVanished(playerId)) {
        return Transition.ALREADY_VANISHED;
      }
      var record = new VanishedPlayerRecord(playerId, flags, System.currentTimeMillis());
      if (!repository.insert(record)) {
        return Transition.NOT_REGISTERED;
      }
      vanishedPlayers.put(playerId, record);
      stateChanged.accept(playerId);
      return Transition.VANISHED;
    }

    if (!isVanished(playerId)) {
      return Transition.ALREADY_VISIBLE;
    }
    repository.delete(playerId);
    vanishedPlayers.remove(playerId);
    stateChanged.accept(playerId);
    return Transition.UNVANISHED;
  }

  private <T> CompletableFuture<T> submit(SqlOperation<T> operation) {
    try {
      return CompletableFuture.supplyAsync(() -> {
        try {
          return operation.run();
        } catch (SQLException e) {
          throw new CompletionException(e);
        }
      }, repository.executor());
    } catch (RejectedExecutionException e) {
      return CompletableFuture.failedFuture(e);
    }
  }

  public enum Transition {
    VANISHED,
    UNVANISHED,
    ALREADY_VANISHED,
    ALREADY_VISIBLE,
    NOT_REGISTERED
  }

  @FunctionalInterface
  private interface SqlOperation<T> {
    T run() throws SQLException;
  }
}
