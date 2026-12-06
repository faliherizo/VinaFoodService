package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Fraîcheur des données comptables publiée à la finance (port {@code DonneesComptables}, VF-27, maquette 18) : connecteur financier
 * actif, fin du dernier chargement réussi et du dernier échoué ; en retard quand le dernier échange a échoué.
 */
public record FraicheurComptableVue(boolean connecteurActif, Optional<Instant> dernierChargement, Optional<Instant> dernierEchec,
                                    boolean enRetard) {

    public FraicheurComptableVue {
        Objects.requireNonNull(dernierChargement, "dernierChargement");
        Objects.requireNonNull(dernierEchec, "dernierEchec");
    }
}
