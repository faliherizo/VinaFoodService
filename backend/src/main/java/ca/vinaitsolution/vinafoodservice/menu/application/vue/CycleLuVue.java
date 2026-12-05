package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Cycle lu et les mets actifs de ses repas (nom, type de plat) ; un mets absent n'a plus de version active. */
public record CycleLuVue(CycleDetailVue detail, Map<UUID, MetsVue> mets) {

    public CycleLuVue {
        Objects.requireNonNull(detail, "detail");
        mets = Map.copyOf(mets);
    }
}
