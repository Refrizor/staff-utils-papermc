package me.refrizor.player;

import me.refrizor.db.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class StaffPlayerRepository {
  private final DatabaseManager databaseManager;

  public StaffPlayerRepository(DatabaseManager databaseManager) {
    this.databaseManager = databaseManager;
  }

  public CompletableFuture<Optional<StaffPlayer>> getStaffPlayer(UUID uuid) {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection();
              PreparedStatement statement =
                  connection.prepareStatement("SELECT * FROM staff_players WHERE mojang_id = ?")) {

            statement.setString(1, uuid.toString());

            try (ResultSet resultSet = statement.executeQuery()) {
              if (resultSet.next()) {
                return Optional.of(StaffPlayerMapper.map(resultSet));
              }

              return Optional.empty();
            }
          } catch (SQLException e) {
            throw new CompletionException(e);
          }
        },
        databaseManager.getExecutor());
  }

  public CompletableFuture<List<StaffPlayer>> getAllStaff() {
    return CompletableFuture.supplyAsync(
        () -> {
          try (Connection connection = databaseManager.getConnection();
              PreparedStatement statement =
                  connection.prepareStatement("SELECT * FROM staff_players");
              ResultSet resultSet = statement.executeQuery()) {

            List<StaffPlayer> staffPlayers = new ArrayList<>();

            while (resultSet.next()) {
              staffPlayers.add(StaffPlayerMapper.map(resultSet));
            }

            return staffPlayers;

          } catch (SQLException e) {
            throw new CompletionException(e);
          }
        },
        databaseManager.getExecutor());
  }


}
