package me.refrizor.player;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class StaffPlayerMapper {
  private StaffPlayerMapper() {}

  public static StaffPlayer map(ResultSet rs) throws SQLException {
    return new StaffPlayer(
        UUID.fromString(rs.getString("mojang_id")),
        rs.getString("mojang_username"),
        rs.getString("role"),
        rs.getLong("added_at_ms"),
        rs.getString("added_by_mojang_id") != null
            ? UUID.fromString(rs.getString("added_by_mojang_id"))
            : null);
  }
}
