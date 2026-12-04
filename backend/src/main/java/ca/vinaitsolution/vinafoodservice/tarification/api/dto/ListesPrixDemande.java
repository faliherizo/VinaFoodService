package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.util.UUID;

/** Filtres des listes de prix (paramètres de requête) : fournisseur, quarantaine seulement, page et taille. */
public record ListesPrixDemande(UUID fournisseurId, Boolean quarantaine, Integer page, Integer taille) {
}
