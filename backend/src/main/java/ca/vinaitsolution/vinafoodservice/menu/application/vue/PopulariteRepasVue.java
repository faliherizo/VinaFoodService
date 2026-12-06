package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Popularité prévue d'un repas du cycle, lue de la prévision (VF-17, ADR 0104) : la date où il sera servi, l'estimation (services
 * retenus, repli), les parts prévues par type de plat (vides : non estimé) et les facteurs publiés.
 */
public record PopulariteRepasVue(RepasDuCycle repas, LocalDate dateReference, Estimation estimation, Map<TypePlatId, BigDecimal> parts,
                                 List<FacteurPopulariteVue> facteurs) {

    /** Estimée ou non, repli et services retenus. */
    public record Estimation(boolean estimee, boolean repli, int observations) {
    }

    public PopulariteRepasVue {
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(dateReference, "dateReference");
        Objects.requireNonNull(estimation, "estimation");
        parts = Map.copyOf(parts);
        facteurs = List.copyOf(facteurs);
    }
}
