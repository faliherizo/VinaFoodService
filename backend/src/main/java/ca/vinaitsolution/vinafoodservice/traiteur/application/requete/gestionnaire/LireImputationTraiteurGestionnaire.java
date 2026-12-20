package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.LireImputationTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;

import java.util.List;

/** Paramètres d'imputation du tenant, ou ceux par défaut (consommation, aucun forfait) à la version 0 (ADR 0176). */
public class LireImputationTraiteurGestionnaire {

    private final ImputationTraiteurLecture imputations;

    public LireImputationTraiteurGestionnaire(ImputationTraiteurLecture imputations) {
        this.imputations = imputations;
    }

    @ReferentielBorne
    public ImputationTraiteurVue traiter(LireImputationTraiteurRequete requete) {
        return imputations.imputation(requete.locataire())
                .orElseGet(() -> new ImputationTraiteurVue(CategorieImputation.CONSOMMATION.name(), List.of(), 0));
    }
}
