package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Réponse de liste SCIM (RFC 7644 §3.4.2) : total, premier rang, nombre rendu et ressources. */
public record ScimListeReponse<T>(List<String> schemas, long totalResults, int startIndex, int itemsPerPage,
                                  @JsonProperty("Resources") List<T> resources) {

    public ScimListeReponse {
        schemas = List.copyOf(schemas);
        resources = List.copyOf(resources);
    }
}
