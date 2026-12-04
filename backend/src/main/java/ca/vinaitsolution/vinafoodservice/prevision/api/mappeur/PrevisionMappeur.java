package ca.vinaitsolution.vinafoodservice.prevision.api.mappeur;

import ca.vinaitsolution.vinafoodservice.prevision.api.dto.CeduleReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ContingentReponse;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.CeduleVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentVue;

/** Vues → réponses HTTP. */
public final class PrevisionMappeur {

    private PrevisionMappeur() {
    }

    public static ContingentReponse contingent(ContingentVue vue) {
        return new ContingentReponse(vue.id(), vue.nom(), vue.effectif(), vue.cedules().stream().map(PrevisionMappeur::cedule).toList());
    }

    private static CeduleReponse cedule(CeduleVue vue) {
        return new CeduleReponse(vue.id(), vue.siteId(), vue.joursPresents(), vue.joursAbsents(), vue.premiereArrivee());
    }
}
