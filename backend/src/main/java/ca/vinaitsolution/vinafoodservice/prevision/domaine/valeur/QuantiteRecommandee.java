package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Quantité recommandée d'un mets, expliquée (EF-25, EF-64, ADR 0104) : des portions entières, leur intervalle, la stratégie, le repli
 * (popularité non estimée ou consommation insuffisamment observée) et les facteurs dont les effets s'additionnent en la quantité.
 */
public record QuantiteRecommandee(int portions, Intervalle intervalle, CodeStrategieQuantites strategie, boolean repli,
                                  List<FacteurQuantite> facteurs) {

    public QuantiteRecommandee {
        Objects.requireNonNull(intervalle, "intervalle");
        Objects.requireNonNull(strategie, "strategie");
        facteurs = List.copyOf(facteurs);
        if (portions < intervalle.minimum() || portions > intervalle.maximum()) {
            throw new IllegalArgumentException("Quantité hors de son intervalle : " + portions);
        }
    }
}
