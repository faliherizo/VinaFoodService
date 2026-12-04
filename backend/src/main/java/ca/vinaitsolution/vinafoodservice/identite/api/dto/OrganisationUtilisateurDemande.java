package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/** Organisation partenaire pour laquelle travaille l'utilisateur. */
public record OrganisationUtilisateurDemande(UUID partenaireId) {
}
