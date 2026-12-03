package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/** {@code installationId} absent (null) : attribution pour tout le tenant. */
public record NouvelleAttributionDemande(UUID roleId, UUID installationId) {
}
