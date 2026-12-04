package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.UUID;

/** Fournisseur du tenant : organisation partenaire de nature fournisseur. */
public record FournisseurReponse(UUID id, String code, String nom) {
}
