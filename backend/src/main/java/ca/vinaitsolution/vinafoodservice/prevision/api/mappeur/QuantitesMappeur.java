package ca.vinaitsolution.vinafoodservice.prevision.api.mappeur;

import ca.vinaitsolution.vinafoodservice.prevision.api.dto.FacteurQuantiteReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.FrequentationRepasReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.MetsRecommandeReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ParametresQuantitesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PrevisionPresencesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.QuantiteRecommandeeReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.QuantitesRecommandeesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresQuantitesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.QuantitesRecommandeesVue;

/** Vues des quantités recommandées → réponses de l'API (VF-18). */
public final class QuantitesMappeur {

    private QuantitesMappeur() {
    }

    public static QuantitesRecommandeesReponse quantites(QuantitesRecommandeesVue vue) {
        QuantitesRecommandeesVue.Parametres parametres = vue.parametres();
        return new QuantitesRecommandeesReponse(parametres.strategie(), parametres.version(), parametres.deduireSurplus(),
                vue.repas().jour(), vue.repas().typeRepasId(), vue.repas().menuPublie(),
                vue.frequentation().map(QuantitesMappeur::frequentation).orElse(null),
                vue.popularite().map(PopulariteMappeur::popularite).orElse(null),
                vue.mets().stream().map(QuantitesMappeur::mets).toList());
    }

    private static FrequentationRepasReponse frequentation(PrevisionPresencesVue.Prevision prevision) {
        return new FrequentationRepasReponse(prevision.valeur(), prevision.minimum(), prevision.maximum(), prevision.strategie(),
                prevision.repli(), prevision.facteurs().stream().map(facteur -> new PrevisionPresencesReponse.Facteur(facteur.source(),
                        facteur.typeId().orElse(null), facteur.detail(), facteur.valeur(), facteur.effet())).toList());
    }

    private static MetsRecommandeReponse mets(QuantitesRecommandeesVue.MetsRecommande mets) {
        return new MetsRecommandeReponse(mets.recetteId(), mets.nom().orElse(null), mets.typePlatId().orElse(null), mets.auMenu(),
                mets.quantite().map(QuantitesMappeur::quantite).orElse(null));
    }

    private static QuantiteRecommandeeReponse quantite(QuantitesRecommandeesVue.Quantite quantite) {
        return new QuantiteRecommandeeReponse(quantite.portions(), quantite.minimum(), quantite.maximum(), quantite.part(),
                quantite.strategie(), quantite.repli(), quantite.facteurs().stream().map(facteur -> new FacteurQuantiteReponse(
                        facteur.source(), facteur.retenu(), facteur.valeur(), facteur.effet(), facteur.observations())).toList());
    }

    public static ParametresQuantitesReponse parametres(ParametresQuantitesVue vue) {
        return new ParametresQuantitesReponse(vue.strategie(), vue.fenetreJours(), vue.minimumObservations(), vue.deduireSurplus(),
                vue.version());
    }
}
