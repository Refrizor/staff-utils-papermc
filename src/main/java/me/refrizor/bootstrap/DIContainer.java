package me.refrizor.bootstrap;

import me.refrizor.db.DatabaseManager;
import me.refrizor.db.audit.AuditLogRepository;
import me.refrizor.player.StaffPlayerService;
import me.refrizor.messages.MessageService;
import me.refrizor.vanish.VanishService;

public class DIContainer {
  private final DatabaseManager databaseManager;
  private final StaffPlayerService staffPlayerService;
  // temp until service todo
  private final AuditLogRepository auditLogRepository;
  private final VanishService vanishService;
  private final MessageService messageService;

  public DIContainer(
      DatabaseManager databaseManager,
      StaffPlayerService staffPlayerService,
      AuditLogRepository auditLogRepository,
      VanishService vanishService,
      MessageService messageService) {
    this.databaseManager = databaseManager;
    this.staffPlayerService = staffPlayerService;
    this.auditLogRepository = auditLogRepository;
    this.vanishService = vanishService;
    this.messageService = messageService;
  }

  public DatabaseManager getDatabaseManager() {
    return databaseManager;
  }

  public StaffPlayerService getStaffPlayerService() {
    return staffPlayerService;
  }

  public MessageService getMessageService() {
    return messageService;
  }

  public VanishService getVanishService() {
    return vanishService;
  }

  public AuditLogRepository getAuditLogRepository() {
    return auditLogRepository;
  }
}
