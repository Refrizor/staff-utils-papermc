package me.refrizor.db.migration;

import java.sql.*;
import java.util.UUID;

public class Migration002DevStuff implements Migration {

  @Override
  public int version() {
    return 2;
  }

  @Override
  public String name() {
    return "dev_stuff";
  }

  @Override
  public void apply(Connection connection) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement(
            """
              INSERT INTO staff_players (
                mojang_id,
                mojang_username,
                role,
                added_at_ms,
                added_by_mojang_id
              )
              VALUES (?, ?, ?, ?, ?);
              """)) {

      statement.setString(1, UUID.randomUUID().toString());
      statement.setString(2, "Test");
      statement.setString(3, "admin");
      statement.setLong(4, System.currentTimeMillis());
      statement.setNull(5, Types.VARCHAR);

      statement.executeUpdate();
    }
  }
}
