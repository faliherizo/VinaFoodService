package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.UUID;

/** Lieu de stockage ; {@code typeId} est absent (null) s'il n'est pas typé. */
public record LieuStockageReponse(UUID id, UUID installationId, String code, String nom, UUID typeId) {
}
