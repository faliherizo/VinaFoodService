package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Membre d'un groupe SCIM : {@code value} est l'{@code id} SCIM du compte provisionné. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScimMembreDemande(String value) {
}
