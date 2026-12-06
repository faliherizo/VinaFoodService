package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un catalogue désigné par le tenant (ADR 0005) : libellés par langue, en vigueur ou retirée. */
public record ReferenceFinanceVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceFinanceVue {
        libelles = Map.copyOf(libelles);
    }
}
