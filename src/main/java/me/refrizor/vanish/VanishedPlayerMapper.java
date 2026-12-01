package me.refrizor.vanish;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

final class VanishedPlayerMapper {
  private VanishedPlayerMapper() {}

  static VanishedPlayerRecord map(ResultSet resultSet) throws SQLException {
    return new VanishedPlayerRecord(
        UUID.fromString(resultSet.getString("playerId")),
        resultSet.getLong("flags"),
        resultSet.getLong("createdAtMs"));
  }
}
