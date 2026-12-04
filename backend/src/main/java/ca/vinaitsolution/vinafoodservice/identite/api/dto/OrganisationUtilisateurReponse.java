package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/** Organisation partenaire de l'utilisateur ; {@code partenaireId} est nul s'il relève du donneur d'ordre. */
public record OrganisationUtilisateurReponse(UUID partenaireId) {
}
