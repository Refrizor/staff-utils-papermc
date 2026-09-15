package me.refrizor.db.audit;

import org.eclipse.sisu.Nullable;

import java.util.UUID;

public record AuditRequest(
    UUID subjectActorId,
    String action,
    @Nullable String worldName,
    AuditResult result,
    @Nullable String reason,
    @Nullable String metadata) {}
