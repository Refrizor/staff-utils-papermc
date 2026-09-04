package me.refrizor.bootstrap;

import me.refrizor.db.DatabaseManager;
import me.refrizor.db.audit.AuditLogRepository;
import me.refrizor.staff.StaffPlayerService;

public class DIContainer {
  private final DatabaseManager databaseManager;
  private final StaffPlayerService staffPlayerService;
  // temp until service todo
  private final AuditLogRepository auditLogRepository;

  public DIContainer(DatabaseManager databaseManager, StaffPlayerService staffPlayerService, AuditLogRepository auditLogRepository) {
    this.databaseManager = databaseManager;
    this.staffPlayerService = staffPlayerService;
    this.auditLogRepository = auditLogRepository;
  }

  public DatabaseManager getDatabaseManager() {
    return databaseManager;
  }

  public StaffPlayerService getStaffPlayerService() {
    return staffPlayerService;
  }

  public AuditLogRepository getAuditLogRepository() {
    return auditLogRepository;
  }
}
