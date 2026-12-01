package me.refrizor.db.audit;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record AuditEntryInput(
    UUID subjectActorId,
    String action,
    @Nullable String worldName,
    String result,
    @Nullable String reason,
    @Nullable String metadata,
    String createdAtMs) {}
