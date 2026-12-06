package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;

import java.util.List;

/**
 * Ce que l'utilisateur peut demander (VF-24) : ses sites lisibles, s'il lit le tenant entier, et les axes qui lui sont ouverts
 * (l'organisation seulement pour le tenant entier).
 */
public record ReferencesPilotageVue(List<SitePilotageVue> sites, boolean organisationEntiere, List<AxeConsolidation> axes) {

    public ReferencesPilotageVue {
        sites = List.copyOf(sites);
        axes = List.copyOf(axes);
    }
}
