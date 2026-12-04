package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Ressource SCIM {@code Group} servie (RFC 7643 §4.2) ; {@code externalId} omis s'il est absent. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ScimGroupeReponse(List<String> schemas, String id, String externalId, String displayName,
                                List<ScimMembreReponse> members, ScimMetaReponse meta) {

    public ScimGroupeReponse {
        schemas = List.copyOf(schemas);
        members = List.copyOf(members);
    }
}
