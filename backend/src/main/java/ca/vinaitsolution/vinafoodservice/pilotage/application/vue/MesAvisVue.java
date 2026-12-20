package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.util.Objects;

/** Page de mes avis d'alertes et nombre de mes avis non lus (VF-50). */
public record MesAvisVue(Page<AvisAlerteVue> page, long nonLus) {

    public MesAvisVue {
        Objects.requireNonNull(page, "page");
    }
}
