package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Cycle lu, les mets actifs de ses repas (nom, type de plat ; un mets absent n'a plus de version active) et le nom affiché des personnes
 * qui l'ont soumis, décidé ou créé (sujet → nom ; un sujet absent n'a plus de compte, VF-90).
 */
public record CycleLuVue(CycleDetailVue detail, Map<UUID, MetsVue> mets, Map<String, String> noms) {

    public CycleLuVue {
        Objects.requireNonNull(detail, "detail");
        mets = Map.copyOf(mets);
        noms = Map.copyOf(noms);
    }

    /** Cycle lu sans nom de personne résolu. */
    public CycleLuVue(CycleDetailVue detail, Map<UUID, MetsVue> mets) {
        this(detail, mets, Map.of());
    }
}
