package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.util.UUID;

/** Commande préparée : identifiant et numéro attribué. */
public record CommandePrepareeReponse(UUID id, String numero) {
}
