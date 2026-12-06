package ca.vinaitsolution.vinafoodservice.prevision.api.mappeur;

import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ChoixObservesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.FacteurPopulariteReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ParametresPopulariteReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PartPopulariteReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PopulariteReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PopularitesRepasReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.TypePlatPopulariteReponse;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresPopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopularitesRepasVue;

import java.util.List;

/** Vues de la popularité → réponses de l'API (VF-17). */
public final class PopulariteMappeur {

    private PopulariteMappeur() {
    }

    public static PopularitesRepasReponse popularites(PopularitesRepasVue vue) {
        return new PopularitesRepasReponse(vue.strategie(), vue.version(), vue.typesPlat().isPresent(),
                vue.typesPlat().orElseGet(List::of).stream().map(type -> new TypePlatPopulariteReponse(type.id(), type.code(),
                        type.libelles(), type.estEnVigueur())).toList(),
                vue.configurations().stream().map(configuration -> new ChoixObservesReponse(configuration.typesPlat(),
                        configuration.observations())).toList(),
                vue.popularite().map(PopulariteMappeur::popularite).orElse(null));
    }

    public static PopulariteReponse popularite(PopulariteVue vue) {
        PopulariteVue.Estimation estimation = vue.estimation();
        return new PopulariteReponse(vue.jour(), vue.typeRepasId(), vue.typesPlat(), estimation.strategie(), estimation.estimee(),
                estimation.repli(), estimation.observations(), estimation.parts().stream().map(part -> new PartPopulariteReponse(
                        part.typePlatId(), part.pourcentage(), part.minimum(), part.maximum())).toList(),
                vue.facteurs().stream().map(facteur -> new FacteurPopulariteReponse(facteur.source(), facteur.retenu(),
                        facteur.valeurs())).toList());
    }

    public static ParametresPopulariteReponse parametres(ParametresPopulariteVue vue) {
        return new ParametresPopulariteReponse(vue.strategie(), vue.fenetreJours(), vue.ecartSaisonJours(), vue.minimumObservations(),
                vue.version());
    }
}
