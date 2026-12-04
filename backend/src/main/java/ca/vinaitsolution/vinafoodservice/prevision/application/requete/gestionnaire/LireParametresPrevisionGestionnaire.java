package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresPrevisionRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresPrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;

/** Paramètres de prévision du tenant, ou ceux par défaut à la version 0 (VF-16, CA-10). */
public class LireParametresPrevisionGestionnaire {

    private final ParametresPrevisionRepository parametres;

    public LireParametresPrevisionGestionnaire(ParametresPrevisionRepository parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresPrevisionVue traiter(LireParametresPrevisionRequete requete) {
        ParametresPrevision lus = parametres.charger(requete.locataire()).orElseGet(() -> ParametresPrevision.parDefaut(requete.locataire()));
        ParametresPrevision.Reglage reglage = lus.reglage();
        return new ParametresPrevisionVue(reglage.strategie().code(), reglage.fenetre().valeur(), reglage.minimum().valeur(),
                lus.revision().version().numero());
    }
}
