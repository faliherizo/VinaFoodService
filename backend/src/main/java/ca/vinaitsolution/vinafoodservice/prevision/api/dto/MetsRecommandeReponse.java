package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.UUID;

/**
 * Un mets du repas (VF-18) : sa recette, son nom et son type de plat (absents pour un mets inconnu du bottin), s'il est au menu
 * approuvé, et sa quantité recommandée (absente pour un mets inconnu ou sans présences prévues).
 */
public record MetsRecommandeReponse(UUID recetteId, String nom, UUID typePlatId, boolean auMenu, QuantiteRecommandeeReponse quantite) {
}
