package me.refrizor.db.migrations;

import me.refrizor.db.Migration;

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
      for (String sql : SCHEMA.split(";")) {
        if (!sql.isBlank()) statement.executeUpdate(sql);
      }
    }
  }

  private static final String SCHEMA =
"""
    CREATE TABLE audit_logs (
      id TEXT PRIMARY KEY,
      subjectActorId TEXT NOT NULL,
      action TEXT NOT NULL,
      worldName TEXT,
      result TEXT NOT NULL,
      reason TEXT,
      metadata TEXT,
      createdAtMs INTEGER NOT NULL DEFAULT (CAST(ROUND(unixepoch('subsec') * 1000) AS INTEGER))
      );
    CREATE INDEX idx_audit_created ON audit_logs (createdAtMs DESC);
    CREATE TABLE staff_players (
      mojang_id TEXT PRIMARY KEY,
      mojang_username TEXT NOT NULL,
      role TEXT NOT NULL,
      added_at_ms INTEGER NOT NULL,
      added_by_mojang_id TEXT
    );
    CREATE INDEX idx_staff_player_role ON staff_players (role);
    CREATE TABLE staff_actions (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      player_uuid TEXT NOT NULL,
      action TEXT NOT NULL,
      created_at INTEGER NOT NULL
    );
    CREATE TABLE vanished_players (
      playerId    UUID PRIMARY KEY REFERENCES staff_players(mojang_id),
      flags       BIGINT NOT NULL DEFAULT 0,
      createdAtMs INTEGER NOT NULL DEFAULT (CAST(ROUND(unixepoch('subsec') * 1000) AS INTEGER))
    );
    CREATE INDEX idx_vanished_players_flags ON vanished_players (flags);
    """;
}
