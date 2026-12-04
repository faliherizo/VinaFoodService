package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.time.Instant;

/** Version dans l'historique d'une recette. */
public record VersionResumeReponse(int numero, String etat, Instant creeeLe, Instant activeeLe, Instant remplaceeLe) {
}
