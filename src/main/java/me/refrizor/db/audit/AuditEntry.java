package me.refrizor.db.audit;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

public class AuditEntry {
  private final UUID id;
  private final UUID subjectActorId;
  private final String action;
  private final String worldName;
  private final String result;
  private final String reason;
  private final String metadata;
  private final String createdAtMs;

  public AuditEntry(UUID id, UUID subjectActorId, String action, @Nullable String worldName, String result, @Nullable String reason, @Nullable String metadata, String createdAtMs) {
    this.id = id;
    this.subjectActorId = subjectActorId;
    this.action = action;
    this.worldName = worldName;
    this.result = result;
    this.reason = reason;
    this.metadata = metadata;
    this.createdAtMs = createdAtMs;
  }

  public UUID getId() {
    return id;
  }

  public UUID getSubjectActorId() {
    return subjectActorId;
  }

  public String getAction() {
    return action;
  }

  public String getWorldName() {
    return worldName;
  }

  public String getResult() {
    return result;
  }

  public String getReason() {
    return reason;
  }

  public String getMetadata() {
    return metadata;
  }

  public String getCreatedAtMs() {
    return createdAtMs;
  }
}
