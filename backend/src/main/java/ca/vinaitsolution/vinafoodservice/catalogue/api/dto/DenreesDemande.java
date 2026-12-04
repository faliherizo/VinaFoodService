package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.UUID;

/** Filtres de la liste des denrées (paramètres de requête) : recherche, catégorie, allergène, retirées comprises, page et taille. */
public record DenreesDemande(String recherche, UUID categorieId, UUID allergeneId, Boolean inclureRetirees, Integer page, Integer taille) {
}
