package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/** Allergène calculé et sa présence. */
public record AllergenePresenceReponse(UUID allergeneId, String presence) {
}
