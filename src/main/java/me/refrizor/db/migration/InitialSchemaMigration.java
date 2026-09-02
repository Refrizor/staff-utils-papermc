package me.refrizor.db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class InitialSchemaMigration implements Migration {

  @Override
  public int version() {
    return 1;
  }

  @Override
  public String name() {
    return "initial_schema";
  }

  @Override
  public void apply(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.executeUpdate(
          """
          CREATE TABLE staff_actions (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              player_uuid TEXT NOT NULL,
              action TEXT NOT NULL,
              created_at INTEGER NOT NULL
          )
          """);
    }
  }
}
