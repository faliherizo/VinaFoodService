package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.UUID;

/** Filtres et page de la liste des alertes : site, type, gravité, état (sans état : nouvelles et vues), page, taille. */
public record AlertesDemande(UUID siteId, String type, String gravite, String etat, Integer page, Integer taille) {
}
