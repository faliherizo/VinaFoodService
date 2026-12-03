package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

/** Plage réseau interne du tenant. */
public record PlageReseauReponse(UUID id, String plage, String libelle) {
}
