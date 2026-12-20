package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;

import java.util.List;

/** Mes cibles d'abonnement et, site par site, les types que je peux y suivre (VF-50). */
public record MesAbonnementsVue(List<CibleAbonnement> cibles, List<SiteAbonnableVue> sites) {

    public MesAbonnementsVue {
        cibles = List.copyOf(cibles);
        sites = List.copyOf(sites);
    }
}
