package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Sort de l'envoi d'un bon par un canal (VF-92) : commande, canal ({@value #COURRIEL} ou {@value #API}) et instant. Types neutres. */
public record SortEnvoiVue(UUID commande, String canal, Instant le) {

    public static final String COURRIEL = "COURRIEL";
    public static final String API = "API";

    public SortEnvoiVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(le, "le");
        if (!Set.of(COURRIEL, API).contains(canal)) {
            throw new IllegalArgumentException("Canal d'envoi inconnu");
        }
    }
}
