package me.refrizor.db.audit;

import java.util.concurrent.CompletableFuture;

public final class AuditRecorder {
  private final AuditLogRepository repository;

  public AuditRecorder(AuditLogRepository repository) {
    this.repository = repository;
  }

  public CompletableFuture<AuditEntry> record(AuditRequest request) {
    return repository.record(
        new AuditEntryInput(
            request.subjectActorId(),
            request.action(),
            request.worldName(),
            request.result().name(),
            request.reason(),
            request.metadata(),
            String.valueOf(System.currentTimeMillis())));
  }
}
