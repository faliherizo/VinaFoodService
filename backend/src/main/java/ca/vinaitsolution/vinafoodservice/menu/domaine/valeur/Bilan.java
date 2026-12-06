package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Bilan d'un état simulé (VF-20) : les indicateurs arrondis, le caractère partiel du coût (un mets inconnu ou un ingrédient non
 * chiffré : le coût est un minimum) et des achats (une denrée à acheter sans coût unitaire), les portions de chaque mets, le besoin
 * de chaque denrée et l'empreinte de chaque repas.
 */
public record Bilan(Map<Indicateur, BigDecimal> indicateurs, Partiel partiel, Map<RecetteId, BigDecimal> portions,
                    Map<UUID, BesoinDenree> denrees, Map<RepasDate, RepasCalcule> repas) {

    /** Coût partiel, achats partiels. */
    public record Partiel(boolean cout, boolean achats) {
    }

    public Bilan {
        indicateurs = Map.copyOf(indicateurs);
        Objects.requireNonNull(partiel, "partiel");
        portions = Map.copyOf(portions);
        denrees = Map.copyOf(denrees);
        repas = Map.copyOf(repas);
    }

    public BigDecimal valeur(Indicateur indicateur) {
        return indicateurs.getOrDefault(indicateur, BigDecimal.ZERO);
    }

    /** Écart de ce bilan sur un autre, indicateur par indicateur. */
    public Map<Indicateur, BigDecimal> ecart(Bilan avant) {
        Map<Indicateur, BigDecimal> ecarts = new EnumMap<>(Indicateur.class);
        for (Indicateur indicateur : Indicateur.values()) {
            ecarts.put(indicateur, valeur(indicateur).subtract(avant.valeur(indicateur)));
        }
        return ecarts;
    }

    /** Repas dont l'empreinte diffère d'un autre bilan : ceux qu'une variation a touchés. */
    public int repasTouches(Bilan avant) {
        return (int) repas.entrySet().stream().filter(entree -> !entree.getValue().equals(avant.repas().get(entree.getKey()))).count();
    }
}
