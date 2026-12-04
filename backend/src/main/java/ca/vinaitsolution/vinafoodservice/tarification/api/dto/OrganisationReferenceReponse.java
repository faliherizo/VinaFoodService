package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.util.UUID;

/** Fournisseur ou site proposé à la saisie : identifiant, code et nom. */
public record OrganisationReferenceReponse(UUID id, String code, String nom) {
}
