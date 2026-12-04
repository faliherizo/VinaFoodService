package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.UUID;

/** Journée d'exception d'un jour du cycle. */
public record JourneeExceptionVue(int jour, UUID journeeThematiqueId) {
}
