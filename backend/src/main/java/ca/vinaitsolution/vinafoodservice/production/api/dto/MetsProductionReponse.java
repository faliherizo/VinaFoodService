package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.util.UUID;

/** Mets du bottin ayant une version active. */
public record MetsProductionReponse(UUID id, String nom) {
}
