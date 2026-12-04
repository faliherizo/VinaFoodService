package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Utilisateur SCIM reçu (RFC 7643 §4.1) ; les attributs que la plateforme ne conserve pas (courriels, téléphones…) sont ignorés :
 * aucun renseignement personnel au-delà du nom affiché (ADR 0111). {@code active} absent : actif.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScimUtilisateurDemande(String userName, String displayName, String externalId, Boolean active, Nom name) {

    /** Nom structuré : seul {@code formatted} sert, à défaut de {@code displayName}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Nom(String formatted) {
    }
}
