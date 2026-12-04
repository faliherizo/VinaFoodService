package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.util.UUID;

/** Filtres des contrats (paramètres de requête) : fournisseur, page et taille. */
public record ContratsDemande(UUID fournisseurId, Integer page, Integer taille) {
}
