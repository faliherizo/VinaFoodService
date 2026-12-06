package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Scénario enregistré tel que listé : nom, période, nombre de variations, sujet de son auteur et instant. */
public record ScenarioResumeVue(UUID id, String nom, LocalDate du, int jours, int variations, String creePar, Instant creeLe) {

    public ScenarioResumeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(creePar, "creePar");
        Objects.requireNonNull(creeLe, "creeLe");
    }
}
