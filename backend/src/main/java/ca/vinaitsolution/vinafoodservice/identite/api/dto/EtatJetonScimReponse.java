package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** État du jeton SCIM du tenant ; {@code emisLe} nul sans jeton actif. */
public record EtatJetonScimReponse(boolean actif, Instant emisLe) {
}
