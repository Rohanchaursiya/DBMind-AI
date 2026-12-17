package ai.dbmind.api.workspace.domain;

import java.time.Instant;
import java.util.UUID;

/** The customer account that owns workspaces. Kept minimal until Team & Access (billing, members). */
public record Organization(UUID id, String name, UUID createdBy, Instant createdAt) {}
