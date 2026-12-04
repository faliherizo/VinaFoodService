package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Filtres du bottin (paramètres de requête) : texte du nom, type de plat, allergène exclu, état, page et taille. */
public record RecettesDemande(String recherche, UUID typePlatId, UUID allergeneExcluId, String etat, Integer page, Integer taille) {
}
