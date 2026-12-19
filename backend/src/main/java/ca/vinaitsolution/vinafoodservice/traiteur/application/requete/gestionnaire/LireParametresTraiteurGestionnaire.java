package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.LireParametresTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;

/** Paramètres du service de traiteur du tenant, ou ceux par défaut à la version 0. */
public class LireParametresTraiteurGestionnaire {

    private final ParametresTraiteurLecture parametres;

    public LireParametresTraiteurGestionnaire(ParametresTraiteurLecture parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresTraiteurVue traiter(LireParametresTraiteurRequete requete) {
        return parametres.parametres(requete.locataire()).orElseGet(() -> new ParametresTraiteurVue(DelaiMinimal.PAR_DEFAUT, false, 0));
    }
}
