package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.util.UUID;

/** Fournisseur sous contrat qui dessert le site. */
public record FournisseurSousContratReponse(UUID id, String nom) {
}
