package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;

import java.time.LocalDate;
import java.util.Objects;

/** Contrôle d'un cycle par les règles actives, à la date des prix des intervalles de coût. */
public record RapportControleVue(LocalDate date, RapportControle rapport) {

    public RapportControleVue {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(rapport, "rapport");
    }
}
