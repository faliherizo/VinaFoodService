package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

/**
 * Taux de pertes observés (VF-13) : portions perdues sur portions produites (servies et perdues), par mets assez observé, sinon
 * celui du site ; zéro sans observation (ADR 0151).
 */
public record TauxPertes(Map<RecetteId, BigDecimal> parMets, BigDecimal site) {

    public static final TauxPertes AUCUN = new TauxPertes(Map.of(), BigDecimal.ZERO);

    public TauxPertes {
        parMets = Map.copyOf(parMets);
        Objects.requireNonNull(site, "site");
    }

    public BigDecimal taux(RecetteId mets) {
        return parMets.getOrDefault(mets, site);
    }
}
