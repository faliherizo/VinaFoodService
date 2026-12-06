package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Cycles de menus d'un site en attente de validation (VF-25). */
public record CyclesSitePubliesVue(UUID siteId, long nombre) {

    public CyclesSitePubliesVue {
        Objects.requireNonNull(siteId, "siteId");
    }
}
