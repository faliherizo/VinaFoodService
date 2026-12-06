package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.FacteurPopulariteCycleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.PopulariteMetsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.PopulariteRepasCycleReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.PopularitesCycleReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopularitesCycleVue;

/** Popularité prévue des repas d'un cycle → réponse de l'API (VF-17). */
public final class PopulariteCycleMappeur {

    private PopulariteCycleMappeur() {
    }

    public static PopularitesCycleReponse popularites(PopularitesCycleVue vue) {
        return new PopularitesCycleReponse(vue.date(), vue.repas().stream().map(PopulariteCycleMappeur::repas).toList());
    }

    private static PopulariteRepasCycleReponse repas(PopularitesCycleVue.Repas repas) {
        PopulariteRepasVue popularite = repas.popularite();
        return new PopulariteRepasCycleReponse(popularite.repas().jour(), popularite.repas().typeRepas().valeur(),
                popularite.dateReference(), popularite.estimation().estimee(), popularite.estimation().repli(),
                popularite.estimation().observations(), repas.mets().stream().map(mets -> new PopulariteMetsReponse(mets.recetteId(),
                        mets.typePlatId().orElse(null), mets.popularite().orElse(null))).toList(),
                popularite.facteurs().stream().map(facteur -> new FacteurPopulariteCycleReponse(facteur.source(), facteur.retenu(),
                        facteur.valeurs())).toList());
    }
}
