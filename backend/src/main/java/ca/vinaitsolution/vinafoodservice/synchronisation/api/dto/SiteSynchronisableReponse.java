package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.UUID;

/** Site que la personne peut synchroniser. */
public record SiteSynchronisableReponse(UUID id, String nom) {
}
