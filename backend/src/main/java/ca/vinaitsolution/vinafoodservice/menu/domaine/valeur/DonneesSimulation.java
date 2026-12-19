package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Ce qu'une simulation a lu (VF-20, ADR 0151) : les menus du cycle et son premier jour, la période, les présences prévues, les
 * ingrédients par portion des mets (chiffrés au site et à la date), le stock théorique des denrées, les taux de pertes observés et
 * la répartition par la popularité observée (ADR 0170).
 */
public record DonneesSimulation(Cycle cycle, PresencesPrevues presences, Map<RecetteId, List<IngredientParPortion>> mets,
                                Map<UUID, BigDecimal> stocks, TauxPertes pertes, RepartitionObservee repartition) {

    public DonneesSimulation {
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(presences, "presences");
        mets = Map.copyOf(mets);
        stocks = Map.copyOf(stocks);
        Objects.requireNonNull(pertes, "pertes");
        Objects.requireNonNull(repartition, "repartition");
    }

    /** Menus du cycle, son premier jour et la période simulée. */
    public record Cycle(MenusCycle menus, LocalDate debut, Horizon horizon) {

        public Cycle {
            Objects.requireNonNull(menus, "menus");
            Objects.requireNonNull(debut, "debut");
            Objects.requireNonNull(horizon, "horizon");
        }

        /** Repas composés servis dans la période. */
        public List<RepasDate> repas() {
            return horizon.repas(menus, debut);
        }
    }

    /** Le mets est-il connu du bottin (une version active chiffrée) ? */
    public boolean connait(RecetteId recette) {
        return mets.containsKey(recette);
    }

    public BigDecimal stock(UUID denree) {
        return stocks.getOrDefault(denree, BigDecimal.ZERO);
    }
}
