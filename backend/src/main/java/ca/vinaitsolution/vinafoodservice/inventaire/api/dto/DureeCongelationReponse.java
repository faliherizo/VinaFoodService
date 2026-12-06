package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Durée de conservation choisie : valeur du référentiel du tenant et sa période ISO 8601. */
public record DureeCongelationReponse(UUID id, String code) {
}
