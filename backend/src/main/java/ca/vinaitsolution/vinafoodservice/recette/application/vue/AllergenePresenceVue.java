package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.UUID;

/** Allergène calculé d'une recette du bottin et sa présence ({@code CONTIENT} ou {@code TRACES}). */
public record AllergenePresenceVue(UUID allergeneId, String presence) {
}
