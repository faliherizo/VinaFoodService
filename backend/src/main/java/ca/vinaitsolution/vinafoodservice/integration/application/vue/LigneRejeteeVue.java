package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Optional;

/** Ligne d'un chargement comptable mise en quarantaine (VF-27) : rang, référence du document comptable et motif stable. */
public record LigneRejeteeVue(int rang, Optional<String> reference, String motif) {
}
