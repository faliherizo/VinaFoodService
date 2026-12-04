package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.util.List;
import java.util.UUID;

/** Contingent tel que listé, avec ses cédules par première arrivée. */
public record ContingentVue(UUID id, String nom, int effectif, List<CeduleVue> cedules) {

    public ContingentVue {
        cedules = List.copyOf(cedules);
    }

    /** Le même contingent, avec ces cédules seulement. */
    public ContingentVue avecCedules(List<CeduleVue> retenues) {
        return new ContingentVue(id, nom, effectif, retenues);
    }
}
