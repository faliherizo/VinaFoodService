package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.util.Objects;

/** Scénario enregistré lu pour être recalculé : son résumé, sa période et ses variations (ADR 0151). */
public record ScenarioVue(ScenarioResumeVue resume, Horizon periode, Variations variations) {

    public ScenarioVue {
        Objects.requireNonNull(resume, "resume");
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(variations, "variations");
    }
}
