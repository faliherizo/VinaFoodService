package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Prévision expliquée (ADR 0104) : sa valeur, son intervalle, la stratégie appliquée et ses facteurs ; {@code repli} dit que la
 * stratégie choisie, faute d'historique, s'est repliée sur les contingents.
 */
public record Recommandation(int valeur, Intervalle intervalle, CodeStrategie strategie, boolean repli,
                             List<FacteurExplicatif> facteurs) {

    public Recommandation {
        Objects.requireNonNull(intervalle, "intervalle");
        Objects.requireNonNull(strategie, "strategie");
        facteurs = List.copyOf(facteurs);
    }
}
