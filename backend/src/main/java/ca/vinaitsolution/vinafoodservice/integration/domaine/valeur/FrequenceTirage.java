package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.Duration;
import java.util.Optional;

/** Intervalle du tirage planifié des listes de prix, en heures (1 à {@value #MAXIMUM}) ; 0 : à la demande seulement. */
public record FrequenceTirage(int heures) {

    public static final int MAXIMUM = 168;
    public static final FrequenceTirage A_LA_DEMANDE = new FrequenceTirage(0);
    public static final String INVALIDE = "integration.echanges.frequence-invalide";

    public FrequenceTirage {
        if (heures < 0 || heures > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("frequenceHeures", INVALIDE);
        }
    }

    public Optional<Duration> intervalle() {
        return heures == 0 ? Optional.empty() : Optional.of(Duration.ofHours(heures));
    }
}
