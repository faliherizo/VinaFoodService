package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Fraîcheur des données comptables vue par la finance (VF-27, maquette 18) : connecteur financier actif, fin du dernier chargement réussi
 * et du dernier échoué ; en retard quand le dernier échange a échoué. Sans connecteur actif, l'écran garde la date de la dernière écriture.
 */
public record FraicheurComptableFinanceVue(boolean connecteurActif, Optional<Instant> dernierChargement, Optional<Instant> dernierEchec,
                                           boolean enRetard) {

    public static final FraicheurComptableFinanceVue SANS_CONNECTEUR = new FraicheurComptableFinanceVue(false, Optional.empty(),
            Optional.empty(), false);

    public FraicheurComptableFinanceVue {
        Objects.requireNonNull(dernierChargement, "dernierChargement");
        Objects.requireNonNull(dernierEchec, "dernierEchec");
    }
}
