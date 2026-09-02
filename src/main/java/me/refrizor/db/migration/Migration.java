package me.refrizor.db.migration;

import java.sql.Connection;
import java.sql.SQLException;

public interface Migration {
  int version();

  String name();

  void apply(Connection connection) throws SQLException;
}
