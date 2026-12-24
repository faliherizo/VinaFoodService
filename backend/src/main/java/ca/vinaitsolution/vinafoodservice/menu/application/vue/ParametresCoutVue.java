package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;

/** Stratégie du coût par convive retenue par le tenant et sa version (VF-89, ADR 0040). */
public record ParametresCoutVue(String strategie, long version) {

    public ParametresCoutVue {
        Objects.requireNonNull(strategie, "strategie");
    }
}
