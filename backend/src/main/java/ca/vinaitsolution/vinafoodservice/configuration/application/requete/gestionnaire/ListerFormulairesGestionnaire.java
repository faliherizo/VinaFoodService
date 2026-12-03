package ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.configuration.application.mappeur.FormulaireVueMappeur;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.ListerFormulairesRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulaireVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.FormulaireRepository;

import java.util.List;

/** Formulaires du tenant et leurs versions, par code (référentiel borné à 200). */
public class ListerFormulairesGestionnaire {

    private final FormulaireRepository formulaires;

    public ListerFormulairesGestionnaire(FormulaireRepository formulaires) {
        this.formulaires = formulaires;
    }

    @ReferentielBorne
    public List<FormulaireVue> traiter(ListerFormulairesRequete requete) {
        return formulaires.lister(requete.locataire()).stream().map(FormulaireVueMappeur::vue).toList();
    }
}
