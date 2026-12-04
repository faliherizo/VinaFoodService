package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;

/** Capacités du point SCIM (RFC 7643 §5) : {@code PATCH} et filtre d'égalité seulement ; ni {@code /Bulk}, ni tri, ni {@code ETag}. */
public record ScimConfigurationReponse(List<String> schemas, Capacite patch, Volume bulk, Filtre filter, Capacite changePassword,
                                       Capacite sort, Capacite etag, List<Schema> authenticationSchemes) {

    public ScimConfigurationReponse {
        schemas = List.copyOf(schemas);
        authenticationSchemes = List.copyOf(authenticationSchemes);
    }

    /** Capacité prise en charge ou non. */
    public record Capacite(boolean supported) {
    }

    /** Opérations groupées : non prises en charge. */
    public record Volume(boolean supported, int maxOperations, int maxPayloadSize) {
    }

    /** Filtre : égalité seulement, au plus {@code maxResults} ressources par appel. */
    public record Filtre(boolean supported, int maxResults) {
    }

    /** Schéma d'authentification : jeton porteur du tenant. */
    public record Schema(String type, String name, String description, boolean primary) {
    }
}
