package me.refrizor;

import me.refrizor.db.DatabaseManager;
import me.refrizor.staff.StaffPlayerService;

public class DIContainer {
  private final DatabaseManager databaseManager;
  private final StaffPlayerService staffPlayerService;

  public DIContainer(DatabaseManager databaseManager, StaffPlayerService staffPlayerService) {
    this.databaseManager = databaseManager;
    this.staffPlayerService = staffPlayerService;
  }

  public DatabaseManager getDatabaseManager() {
    return databaseManager;
  }

  public StaffPlayerService getStaffPlayerService() {
    return staffPlayerService;
  }
}
