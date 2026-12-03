package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;

/** Session de démonstration ouverte : jeton d'accès et son expiration (ADR 0018). Le jeton n'apparaît dans aucun journal. */
public record SessionDemonstrationVue(String jeton, Instant expireLe) {

    @Override
    public String toString() {
        return "SessionDemonstrationVue[expireLe=" + expireLe + "]";
    }
}
