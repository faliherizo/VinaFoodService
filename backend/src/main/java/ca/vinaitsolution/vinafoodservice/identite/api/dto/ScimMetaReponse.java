package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Métadonnées d'une ressource SCIM : type et adresse relative. */
public record ScimMetaReponse(String resourceType, String location) {
}
