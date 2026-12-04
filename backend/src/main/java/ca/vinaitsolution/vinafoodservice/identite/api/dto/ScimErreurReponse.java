package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Erreur SCIM (RFC 7644 §3.12) : statut en texte, type SCIM ({@code uniqueness}, {@code invalidFilter}…) et code stable. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ScimErreurReponse(List<String> schemas, String status, String scimType, String detail) {

    public ScimErreurReponse {
        schemas = List.copyOf(schemas);
    }
}
