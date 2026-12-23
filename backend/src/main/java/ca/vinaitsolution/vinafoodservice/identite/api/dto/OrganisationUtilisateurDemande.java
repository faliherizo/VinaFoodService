package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/**
 * Organisation pour laquelle travaille l'utilisateur, à partir du jour de la demande (ADR 0201) : soit {@code donneurOrdre} vrai,
 * soit {@code partenaireId} — un et un seul. Aucune date : le serveur date le changement.
 */
public record OrganisationUtilisateurDemande(UUID partenaireId, Boolean donneurOrdre) {
}
