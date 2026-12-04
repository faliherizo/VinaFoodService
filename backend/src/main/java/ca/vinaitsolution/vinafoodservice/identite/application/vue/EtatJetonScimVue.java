package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;

/** Jeton SCIM actif du tenant : seul l'instant d'émission se lit, jamais le secret ni son empreinte. */
public record EtatJetonScimVue(Instant emisLe) {
}
