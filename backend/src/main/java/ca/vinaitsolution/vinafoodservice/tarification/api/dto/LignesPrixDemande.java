package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

/** Filtres des lignes d'une liste (paramètres de requête) : statut, page et taille. */
public record LignesPrixDemande(String statut, Integer page, Integer taille) {
}
