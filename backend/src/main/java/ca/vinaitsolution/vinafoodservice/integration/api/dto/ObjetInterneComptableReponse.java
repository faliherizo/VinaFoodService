package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.UUID;

/** Objet interne qu'une correspondance peut désigner (VF-27) : site ou fournisseur, son code et son nom. */
public record ObjetInterneComptableReponse(UUID id, String code, String nom) {
}
