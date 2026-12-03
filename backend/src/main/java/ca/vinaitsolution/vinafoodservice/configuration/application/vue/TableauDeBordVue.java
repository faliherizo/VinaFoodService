package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;

/** Composition du tableau de bord (indicateurs retenus, dans l'ordre), indicateurs disponibles et provenance. */
public record TableauDeBordVue(List<String> indicateurs, List<String> disponibles, boolean estParDefaut) {

    public TableauDeBordVue {
        indicateurs = List.copyOf(indicateurs);
        disponibles = List.copyOf(disponibles);
    }
}
