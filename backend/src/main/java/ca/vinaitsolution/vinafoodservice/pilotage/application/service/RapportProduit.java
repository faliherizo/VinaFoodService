package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExplicationVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;

import java.util.List;
import java.util.Objects;

/** Rapport calculé, toutes lignes comprises, avant sa pagination ou son export (VF-24). */
public record RapportProduit(ParametresRapport parametres, LigneRapportVue total, List<LigneRapportVue> lignes,
                             ExplicationVue explication) {

    public RapportProduit {
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(total, "total");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(explication, "explication");
    }

    /** Le rapport avec la page de lignes demandée (ou toutes, pour un export). */
    public RapportCoutsVue vue(Page<LigneRapportVue> page) {
        return new RapportCoutsVue(new RapportCoutsVue.Cadre(parametres.rapport(), parametres.periodicite(), parametres.axe(),
                new RapportCoutsVue.Periodes(parametres.a(), parametres.b())), total, page, explication);
    }
}
