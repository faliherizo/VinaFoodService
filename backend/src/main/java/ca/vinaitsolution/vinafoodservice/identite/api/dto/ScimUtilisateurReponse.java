package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;

/** Ressource SCIM {@code User} servie (RFC 7643 §4.1). */
public record ScimUtilisateurReponse(List<String> schemas, String id, String externalId, String userName, String displayName,
                                     boolean active, ScimMetaReponse meta) {

    public ScimUtilisateurReponse {
        schemas = List.copyOf(schemas);
    }
}
