package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

import java.util.List;

/** Requête SCIM {@code PATCH} (RFC 7644 §3.5.2) : opérations {@code add}, {@code remove}, {@code replace}, appliquées dans l'ordre. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScimModificationDemande(@JsonProperty("Operations") List<Operation> operations) {

    /** Une opération ; {@code path} absent : {@code value} est un objet d'attributs. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Operation(String op, String path, JsonNode value) {
    }
}
