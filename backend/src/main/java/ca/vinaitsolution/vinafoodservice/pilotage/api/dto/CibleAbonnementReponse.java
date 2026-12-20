package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.UUID;

/** Cible d'un abonnement aux alertes (VF-50) : site (absent : tous les sites) et type d'alerte. */
public record CibleAbonnementReponse(UUID siteId, String type) {
}
