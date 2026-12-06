package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasDate;

import java.util.Map;
import java.util.Objects;

/**
 * Présences prévues par repas (jour, type de repas) et code de la stratégie de prévision du tenant ; {@code estDesigne} faux si le
 * tenant n'a désigné aucun type de repas pour la prévision (aucune présence n'est alors prévue).
 */
public record PresencesPrevuesVue(String strategie, boolean estDesigne, Map<RepasDate, Integer> presences) {

    public PresencesPrevuesVue {
        Objects.requireNonNull(strategie, "strategie");
        presences = Map.copyOf(presences);
    }
}
