package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.util.UUID;

/** Fournisseur d'un contrat qui dessert le site à la date ; nom vide si l'organisation ne le connaît plus. */
public record FournisseurSiteReponse(UUID id, String nom) {
}
