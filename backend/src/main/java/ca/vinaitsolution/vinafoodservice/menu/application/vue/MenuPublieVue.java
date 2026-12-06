package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Menu approuvé d'une date (VF-09) : le cycle qui la sert, son jour du cycle et ses repas composés (type, recettes dans l'ordre). */
public record MenuPublieVue(LocalDate jour, UUID cycleId, int jourCycle, List<Repas> repas) {

    /** Repas composé : type de repas et recettes offertes. */
    public record Repas(UUID typeRepasId, List<UUID> recettes) {

        public Repas {
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            recettes = List.copyOf(recettes);
        }
    }

    public MenuPublieVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(cycleId, "cycleId");
        repas = List.copyOf(repas);
    }
}
