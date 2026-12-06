package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.UUID;

/**
 * Paramètres de requête d'un tableau de bord : profil ({@code TERRAIN}, {@code GESTIONNAIRE}, {@code DIRECTION},
 * {@code ORGANISATION} ; le premier offert s'il est absent) et site facultatif (terrain : le premier lisible).
 */
public record TableauDeBordPilotageDemande(String profil, UUID siteId) {
}
