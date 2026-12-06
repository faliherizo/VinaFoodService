package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.requete.LireParametresProductionRequete;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;

/** Paramètres de production du tenant, ou ceux par défaut à la version 0. */
public class LireParametresProductionGestionnaire {

    private final ParametresProductionLecture parametres;

    public LireParametresProductionGestionnaire(ParametresProductionLecture parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresProductionVue traiter(LireParametresProductionRequete requete) {
        return parametres.parametres(requete.locataire()).orElseGet(() -> {
            ParametresProduction.Reglage reglage = ParametresProduction.parDefaut(requete.locataire()).reglage();
            return new ParametresProductionVue(reglage.seuil().pourcentage(), reglage.conservation().jours(), 0);
        });
    }
}
