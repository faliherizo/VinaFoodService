package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Popularité relative estimée des choix d'un repas (EF-23, ADR 0104) : la stratégie, les parts par type (vides si non estimée), le
 * nombre de services retenus, {@code repli} si des critères ont été relâchés, et les facteurs publiés.
 */
public record EstimationPopularite(CodeStrategiePopularite strategie, boolean estimee, boolean repli, int observations,
                                   List<PartPopularite> parts, List<FacteurPopularite> facteurs) {

    public EstimationPopularite {
        Objects.requireNonNull(strategie, "strategie");
        parts = List.copyOf(parts);
        facteurs = List.copyOf(facteurs);
        if (estimee == parts.isEmpty()) {
            throw new IllegalArgumentException("Une estimation a des parts, et seulement elle");
        }
    }

    /** La même estimation, un facteur publié de plus (services écartés, VF-39). */
    public EstimationPopularite avec(FacteurPopularite facteur) {
        List<FacteurPopularite> complets = new ArrayList<>(facteurs);
        complets.add(facteur);
        return new EstimationPopularite(strategie, estimee, repli, observations, parts, complets);
    }
}
