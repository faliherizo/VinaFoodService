package ca.vinaitsolution.vinafoodservice.menu.api.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.api.dto.DecisionRecommandationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.FacteurRecommandationReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.MetsRecommandeReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.PropositionReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.RecommandationsReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReemploiIntrouvableReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReemploiSurplusReponse;
import ca.vinaitsolution.vinafoodservice.menu.api.dto.ReemploisReponse;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RecommandationsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReemploisVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReemploiIntrouvable;

import java.util.List;
import java.util.stream.Stream;

/** Vues des recommandations → réponses HTTP (VF-19). */
public final class RecommandationMappeur {

    private RecommandationMappeur() {
    }

    public static RecommandationsReponse recommandations(RecommandationsVue vue) {
        return new RecommandationsReponse(vue.cycle().id(), vue.cycle().version(), vue.cycle().etat(), vue.cycle().modifiable(),
                vue.strategie(), vue.strategies(), vue.horizon().du(), vue.horizon().au(),
                vue.recommandations().propositions().stream().map(proposition -> proposition(vue, proposition)).toList(),
                vue.recommandations().introuvables().stream().map(introuvable -> introuvable(vue, introuvable)).toList(),
                facteurs(concatener(vue.facteurs(), vue.recommandations().facteurs())));
    }

    private static PropositionReponse proposition(RecommandationsVue vue, Proposition proposition) {
        return new PropositionReponse(proposition.cle(), proposition.strategie().valeur(), proposition.repas().repas().jour(),
                proposition.repas().repas().typeRepas().valeur(), proposition.repas().date(),
                proposition.remplace().map(recette -> mets(vue, recette)).orElse(null), mets(vue, proposition.propose()),
                proposition.surplus().orElse(null), proposition.estDatee(), proposition.gain(), facteurs(proposition.facteurs()));
    }

    private static ReemploiIntrouvableReponse introuvable(RecommandationsVue vue, ReemploiIntrouvable introuvable) {
        return new ReemploiIntrouvableReponse(introuvable.surplus(), introuvable.recette().valeur(),
                vue.nom(introuvable.recette()).orElse(null), introuvable.portions(), introuvable.congelerAvant(),
                facteurs(introuvable.facteurs()));
    }

    private static MetsRecommandeReponse mets(RecommandationsVue vue, RecetteId recette) {
        return new MetsRecommandeReponse(recette.valeur(), vue.nom(recette).orElse(null));
    }

    public static DecisionRecommandationReponse decision(DecisionRecommandationVue vue) {
        return new DecisionRecommandationReponse(vue.id(), vue.strategie(), vue.decision(), vue.repas().jour(), vue.repas().typeRepasId(),
                vue.repas().date(), vue.mets().remplaceId().orElse(null), vue.mets().remplaceNom().orElse(null), vue.mets().proposeId(),
                vue.mets().proposeNom(), vue.mets().surplusId().orElse(null), vue.motif().orElse(null), facteurs(vue.facteurs()),
                vue.trace().versionCycle(), vue.trace().decidePar(), vue.trace().decideLe());
    }

    public static ReemploisReponse reemplois(ReemploisVue vue) {
        return new ReemploisReponse(vue.jour(), vue.cycleId().orElse(null), vue.reemplois().stream()
                .map(reemploi -> new ReemploiSurplusReponse(reemploi.surplusId(), reemploi.etat(),
                        reemploi.service().map(ReemploisVue.Service::date).orElse(null),
                        reemploi.service().map(ReemploisVue.Service::jourCycle).orElse(null),
                        reemploi.service().map(ReemploisVue.Service::typeRepasId).orElse(null), reemploi.remplaceId().orElse(null),
                        reemploi.congelerAvant().orElse(null))).toList());
    }

    private static List<FacteurRecommandationReponse> facteurs(List<Facteur> facteurs) {
        return facteurs.stream().map(facteur -> new FacteurRecommandationReponse(facteur.code(), facteur.valeur())).toList();
    }

    private static List<Facteur> concatener(List<Facteur> premiers, List<Facteur> seconds) {
        return Stream.concat(premiers.stream(), seconds.stream()).toList();
    }
}
