package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.UUID;

/** Fournisseur du tenant auquel un connecteur peut être réglé. */
public record FournisseurConnectableReponse(UUID id, String code, String nom) {
}
