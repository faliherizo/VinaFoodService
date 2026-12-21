package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Canal de mes avis (VF-59) : mon adresse nominative si mon compte en a une, le courriel consenti ou non, la date du consentement ou
 * du dernier retrait, la langue du courriel et le plafond quotidien du tenant.
 */
public record CanalAvisVue(Optional<String> adresse, Optional<Instant> consentiLe, Optional<Instant> retireLe, String langue,
                           int plafondQuotidien) {

    public CanalAvisVue {
        Objects.requireNonNull(adresse, "adresse");
        Objects.requireNonNull(consentiLe, "consentiLe");
        Objects.requireNonNull(retireLe, "retireLe");
        Objects.requireNonNull(langue, "langue");
    }

    public boolean courriel() {
        return consentiLe.isPresent();
    }
}
