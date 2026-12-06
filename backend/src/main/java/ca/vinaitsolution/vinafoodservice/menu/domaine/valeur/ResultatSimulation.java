package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Résultat d'une simulation : bilan de référence (le cycle tel qu'il est), bilan du scénario et effet de chaque variation. */
public record ResultatSimulation(Bilan reference, Bilan scenario, List<EffetVariation> effets) {

    public ResultatSimulation {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(scenario, "scenario");
        effets = List.copyOf(effets);
    }

    public BigDecimal ecart(Indicateur indicateur) {
        return scenario.valeur(indicateur).subtract(reference.valeur(indicateur));
    }
}
