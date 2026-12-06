package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ChoixOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.LocalDate;

/** Vue publiée d'une estimation de popularité (VF-17) : la même pour l'écran et pour les autres modules. */
public final class PublicationPopularite {

    private PublicationPopularite() {
    }

    public static PopulariteVue vue(LocalDate jour, TypeRepasId typeRepas, ChoixOfferts configuration,
                                    EstimationPopularite estimation) {
        return new PopulariteVue(jour, typeRepas.valeur(), configuration.liste().stream().map(TypePlatId::valeur).toList(),
                new PopulariteVue.Estimation(estimation.strategie().code(), estimation.estimee(), estimation.repli(),
                        estimation.observations(), estimation.parts().stream().map(part -> new PopulariteVue.Part(part.type().valeur(),
                        part.pourcentage(), part.minimum(), part.maximum())).toList()),
                estimation.facteurs().stream().map(facteur -> new PopulariteVue.Facteur(facteur.source().name(), facteur.retenu(),
                        facteur.valeurs())).toList());
    }
}
