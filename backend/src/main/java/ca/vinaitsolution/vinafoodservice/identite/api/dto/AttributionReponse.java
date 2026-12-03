package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/** {@code installationId} absent (null) : attribution pour tout le tenant. */
public record AttributionReponse(UUID id, UUID roleId, String codeRole, UUID installationId) {
}
