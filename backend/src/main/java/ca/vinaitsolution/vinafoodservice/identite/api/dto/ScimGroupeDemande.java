package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Groupe SCIM reçu (RFC 7643 §4.2) : nom, identifiant externe, membres désignés par leur {@code id} SCIM. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScimGroupeDemande(String displayName, String externalId, List<ScimMembreDemande> members) {
}
