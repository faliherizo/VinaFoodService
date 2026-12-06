package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Popularité prévue des repas composés d'un cycle (VF-17, EF-24), à partir d'une date : chaque repas qui offre au moins un mets
 * typé, ses mets dans l'ordre servi avec leur popularité prévue, et les facteurs.
 */
public record PopularitesCycleVue(LocalDate date, List<Repas> repas) {

    /** Repas du cycle et sa popularité prévue. */
    public record Repas(PopulariteRepasVue popularite, List<Mets> mets) {

        public Repas {
            Objects.requireNonNull(popularite, "popularite");
            mets = List.copyOf(mets);
        }
    }

    /** Mets servi : son type (absent : sans version active ou sans type) et sa popularité prévue (absente : non estimée). */
    public record Mets(UUID recetteId, Optional<UUID> typePlatId, Optional<BigDecimal> popularite) {
    }

    public PopularitesCycleVue {
        Objects.requireNonNull(date, "date");
        repas = List.copyOf(repas);
    }
}
